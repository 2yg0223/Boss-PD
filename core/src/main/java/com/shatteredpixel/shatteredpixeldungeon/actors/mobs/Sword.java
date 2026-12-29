package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/**
 * The Sword (Demon Sword): boss of the boss2 floor. It is made when the hero touches the
 * SwordImage on the altar.
 *
 * At full health it deals 5 damage, moves 2 cells per turn and attacks twice per turn. It gets
 * weaker as its health goes down, and is at its weakest (1 damage, 1 cell and 1 attack per 2
 * turns) with 10% health left. Every attack that lands has a 40% chance
 * to make the hero bleed (starting at 3 damage). It takes half of all damage (50% resistance),
 * and loses 1 health on every attack it makes (a reckless sword). When the hero parries one of
 * its attacks, it loses 3 more health, is knocked 1 cell back, like a roll, and then rests for
 * a while (see onParried).
 *
 * Name and description are in the messages files.
 */
public class Sword extends Mob {

	//attack damage (before the hero's armor) at full health, and at the lowest
	private static final int DAMAGE_FULL = 5;
	private static final int DAMAGE_LOWEST = 1;

	//The less health it has, the weaker it gets: all its stats are at the lowest when it has
	// this share of its health left (10%), and in between they go down in a straight line.
	private static final float LOWEST_AT_HEALTH = 0.1f;

	//1 at full health, 0 at 10% health or less
	private float vigor() {
		float f = (HP / (float)HT - LOWEST_AT_HEALTH) / (1f - LOWEST_AT_HEALTH);
		return Math.max( 0f, Math.min( 1f, f ) );
	}

	//Speed of moving and of attacking compared to full health: 1 at full health (2 cells and
	// 2 attacks per turn), 1/4 at the lowest (1 cell and 1 attack per 2 turns).
	private float speedFactor() {
		return 0.25f + 0.75f * vigor();
	}

	//It takes this share of every damage it would take (50% damage resistance). Its own
	// losses below are not damage, so this doesn't touch them.
	private static final float DAMAGE_TAKEN = 0.5f;

	//Health it loses by itself: on every attack it makes (hit, miss or parried), and when the
	// hero parries one of its attacks.
	private static final int ATTACK_HEALTH_COST = 1;
	private static final int PARRY_HEALTH_COST = 3;

	//each attack that lands: this chance to make the hero bleed, starting at this much damage
	private static final float BLEED_CHANCE = 0.4f;
	private static final float BLEED_START = 3f;

	{
		spriteClass = SwordSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 5;

		//2 cells per turn (moving costs 1 / speed of a turn)
		baseSpeed = 2f;

		//goes after the hero as soon as it is born
		state = HUNTING;

		properties.add(Property.BOSS);
		properties.add(Property.INORGANIC);
	}

	//moving: 2 cells per turn at full health, 1 cell per 2 turns at the lowest
	@Override
	public float speed() {
		return super.speed() * speedFactor();
	}

	//attacking: 2 attacks per turn at full health, 1 attack per 2 turns at the lowest
	@Override
	public float attackDelay() {
		return super.attackDelay() / (2f * speedFactor());
	}

	//5 at full health, 1 at the lowest (always the same number, no range)
	@Override
	public int damageRoll() {
		return Math.round( DAMAGE_LOWEST + (DAMAGE_FULL - DAMAGE_LOWEST) * vigor() );
	}

	@Override
	public int attackSkill( Char target ) {
		//every attack hits: only the hero's roll (evasion) and parry (block) stop it
		return INFINITE_ACCURACY;
	}

	//---- Losing the hero: the hero rolls past it ----
	//When the hero's roll goes past the sword (the sword is beside the roll's path, not behind
	// the start and not beyond the landing cell), the sword loses sight of the hero and loses
	// its next turn. While it is lost the hero's hit is a surprise attack: it can't dodge it,
	// and the damage is multiplied (SURPRISE_DAMAGE_MULTI, a temporary number).
	private static final float SURPRISE_DAMAGE_MULTI = 2f;
	//how far from the roll's line the sword can be and still be passed (in cells)
	private static final float PASS_DISTANCE = 1.01f;

	private boolean lostHero = false;
	//its lost turn has started (it is standing there doing nothing)
	private boolean lostSkipped = false;

	//called by the roll skill when the hero rolled from one cell to another
	public static void onHeroRolled( int from, int to ) {
		if (Dungeon.level == null) return;
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof Sword) {
				((Sword)mob).checkRolledPast( from, to );
			}
		}
	}

	private void checkRolledPast( int from, int to ) {
		if (!isAlive() || finalePending || skipFinale || lostHero || state != HUNTING) return;

		int w = Dungeon.level.width();
		//the roll (d) and the sword's place seen from the start (s), in cells
		float dx = to % w - from % w;
		float dy = to / w - from / w;
		float sx = pos % w - from % w;
		float sy = pos / w - from / w;
		float dd = dx * dx + dy * dy;
		if (dd == 0) return;

		//t: where along the roll the sword is (0 = at the start, 1 = at the landing cell)
		float t = (sx * dx + sy * dy) / dd;
		//how far from the roll's line it is
		float side = Math.abs( sx * dy - sy * dx ) / (float)Math.sqrt( dd );
		if (t < 0f || t > 1f || side > PASS_DISTANCE) return;

		lostHero = true;
		lostSkipped = false;
		enemySeen = false;
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "?" );
		}
	}

	//while it is lost the hero's attack is a surprise attack
	@Override
	public boolean surprisedBy( Char enemy, boolean attacking ) {
		if (lostHero && enemy == Dungeon.hero && (!attacking || enemy.canSurpriseAttack())) {
			return true;
		}
		return super.surprisedBy( enemy, attacking );
	}

	//50% damage resistance (an odd number is rounded up or down by chance, so it is 50% on average)
	@Override
	public void damage( int dmg, Object src ) {
		//the surprise attack lands harder, and it is over once it has landed
		if (lostHero && src == Dungeon.hero) {
			dmg = Math.round( dmg * SURPRISE_DAMAGE_MULTI );
			lostHero = false;
			lostSkipped = false;
		}

		float taken = dmg * DAMAGE_TAKEN;
		int whole = (int)taken;
		if (Random.Float() < taken - whole) whole++;

		//during the finale it can't be hurt any more
		if (finalePending) return;

		if (whole >= HP) {
			//this would kill it: the finale starts instead
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( HP ) );
			}
			beginFinale();
			return;
		}
		super.damage( whole, src );
		speakStages();
	}

	//Health lost by itself: not damage, so no resistance, and nothing can block it. At health 0
	// the finale starts (see below).
	private void loseHealth( int amount ) {
		if (amount <= 0 || !isAlive() || finalePending) return;

		int lost = Math.min( amount, HP );
		if (sprite != null) {
			sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( lost ) );
		}
		if (amount >= HP) {
			//health 0: it doesn't break at once, the finale starts instead
			beginFinale();
		} else {
			HP -= amount;
			speakStages();
		}
	}

	//every attack costs the sword health, whether it hits, misses or is parried
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean hit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		loseHealth( ATTACK_HEALTH_COST );
		return hit;
	}

	//an attack that landed: 40% to make the hero bleed, starting at 3 damage
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		if (enemy.isAlive() && Random.Float() < BLEED_CHANCE) {
			Bleeding bleeding = Buff.affect( enemy, Bleeding.class );
			//start exactly at 3 (Bleeding.set would lower it). A stronger bleed that is already
			// there is not stacked on, only raised to 3 if it is weaker.
			if (bleeding.level() < BLEED_START) {
				bleeding.extend( BLEED_START - bleeding.level() );
				enemy.needsIncomingDOTUpdate = true;
			}
		}

		return damage;
	}

	//the hero parried an attack: the sword loses 3 health, is knocked 1 cell back and then rests
	// for a while, longer the less health it has
	@Override
	public void onParried( Char defender ) {
		//the parry hurts the sword. If that breaks it, that's all
		loseHealth( PARRY_HEALTH_COST );
		if (finalePending) return;

		knockBack( defender );

		//then it stays still for a while: the less health, the longer
		// (more than 60% health: it acts right away, 60% or less: 1 turn, 40% or less: 2 turns,
		// 20% or less: 3 turns; on top of the time its attack takes anyway)
		float health = HP / (float)HT;
		int rest = health <= 0.2f ? 3 : health <= 0.4f ? 2 : health <= 0.6f ? 1 : 0;
		if (rest > 0) {
			spend( rest * TICK );
		}
	}

	//knocked 1 cell back, away from the hero. Same movement as the hero's roll: a flat, fast
	// slide, the position changes at once.
	private void knockBack( Char defender ) {
		int w = Dungeon.level.width();
		int dx = Integer.signum( pos % w - defender.pos % w );
		int dy = Integer.signum( pos / w - defender.pos / w );
		if (dx == 0 && dy == 0) return;

		int x = pos % w + dx;
		int y = pos / w + dy;
		if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) return;

		int dest = x + y * w;
		if (!Dungeon.level.passable[dest] || Dungeon.level.avoid[dest] || Actor.findChar( dest ) != null) {
			return;
		}

		if (sprite != null) {
			//white smoke, same as the roll
			sprite.emitter().start( Speck.factory( Speck.JET ), 0.01f, 6 );
			sprite.jump( pos, dest, 0, 0.2f, null );
		}

		if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) {
			Door.leave( pos );
		}
		pos = dest;
		Dungeon.level.occupyCell( this );
	}

	//---- The finale: at health 0 ----
	//It rushes to the hero in 0.2 seconds and hits again and again: one hit every 0.2 seconds at
	// first, then slower and slower over 5 seconds until it is 1 hit every 2 seconds. Then it
	// shakes (nothing to see for now) for 2 seconds, makes one last hit, and bursts. All of these
	// hits are parried: no damage, no text. The game waits (nothing else acts) until it is over.
	private static final float FINALE_APPROACH_TIME = 0.2f;
	private static final float FINALE_FAST_INTERVAL = 0.2f;
	private static final float FINALE_SLOW_INTERVAL = 2f;
	private static final float FINALE_RAMP_TIME = 5f;

	//health is 0 but it is still here until the finale starts (on its next turn)
	private boolean finalePending = false;

	private void beginFinale() {
		HP = 0;
		//alive although its health is 0, until the finale is over
		deathMarked = true;
		finalePending = true;
	}

	//Set when a game is loaded that was saved in the middle of the finale: the finale is skipped
	// on the next turn and it just bursts (see restoreFromBundle)
	private boolean skipFinale = false;

	@Override
	protected boolean act() {
		if (skipFinale) {
			skipFinale = false;
			deathMarked = false;
			die( this );
			return true;
		}
		if (lostHero) {
			if (!lostSkipped) {
				//its lost turn: it stands there, not knowing where the hero is
				lostSkipped = true;
				spend( TICK );
				return true;
			}
			lostHero = false;
			lostSkipped = false;
		}
		if (finalePending) {
			finalePending = false;
			runFinale();
			//the finale ends the turn itself with next()
			return false;
		}
		return super.act();
	}

	private void later( float time, final Runnable what ) {
		if (sprite == null || sprite.parent == null) {
			what.run();
			return;
		}
		sprite.parent.add( new Delayer( time ) {
			@Override
			protected void onComplete() {
				what.run();
			}
		} );
	}

	private void runFinale() {
		final Char hero = Dungeon.hero;
		//the hero stands still during the scene (no walking animation)
		Cutscene.freezeHero();

		//no floating up and down in the finale
		if (sprite instanceof SwordSprite) {
			((SwordSprite)sprite).finale = true;
		}

		//the rush: next to the hero in 0.2 seconds
		if (!Dungeon.level.adjacent( pos, hero.pos )) {
			int best = -1;
			for (int i : PathFinder.NEIGHBOURS8) {
				int c = hero.pos + i;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.avoid[c] || Actor.findChar( c ) != null) continue;
				if (best == -1 || Dungeon.level.distance( pos, c ) < Dungeon.level.distance( pos, best )) {
					best = c;
				}
			}
			if (best != -1) {
				if (sprite != null) {
					sprite.jump( pos, best, 0, FINALE_APPROACH_TIME, null );
				}
				if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) {
					Door.leave( pos );
				}
				pos = best;
				Dungeon.level.occupyCell( this );
			}
		}

		later( FINALE_APPROACH_TIME, new Runnable() {
			@Override
			public void run() {
				finaleStrike( 0f, false );
			}
		} );
	}

	//t: seconds since the first hit. last: this is the last hit
	private void finaleStrike( final float t, boolean last ) {
		Char hero = Dungeon.hero;

		//the hit is parried: the swing and the sound, no damage and no text
		if (sprite != null) {
			sprite.attack( hero.pos, new Callback() {
				@Override
				public void call() {
					sprite.idle();
				}
			} );
		}
		Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1f, Random.Float( 0.96f, 1.05f ) );

		if (last) {
			//the shaking is over and the view goes back to the hero
			setTrembling( false );
			if (Camera.main != null && hero.sprite != null) {
				Camera.main.panFollow( hero.sprite, 20f );
			}
			//it bursts
			deathMarked = false;
			die( this );
			next();
			return;
		}

		float interval = FINALE_FAST_INTERVAL
				+ (FINALE_SLOW_INTERVAL - FINALE_FAST_INTERVAL) * Math.min( 1f, t / FINALE_RAMP_TIME );
		//when the 5 seconds are over the wait for the last hit is 2 seconds
		final boolean nextIsLast = t + interval >= FINALE_RAMP_TIME;
		final float wait = nextIsLast ? FINALE_SLOW_INTERVAL : interval;
		if (nextIsLast) {
			//the wait for the last hit: it shakes, and the view stays on it
			setTrembling( true );
			if (Camera.main != null && sprite != null) {
				Camera.main.panFollow( sprite, 20f );
			}
		}
		later( wait, new Runnable() {
			@Override
			public void run() {
				finaleStrike( t + wait, nextIsLast );
			}
		} );
	}

	private void setTrembling( boolean on ) {
		if (sprite instanceof SwordSprite) {
			((SwordSprite)sprite).trembling = on;
		}
	}

	//---- Lines when its health gets low (orange, in the log, with its name) ----
	//stage 1 = 60% or less, 2 = 40% or less, 3 = 20% or less. Each is said once.
	private int spokenStage = 0;

	private static final String[][] STAGE_LINES = {
			{ "stage1" },
			{ "stage2a", "stage2b" },
			{ "stage3" }
	};

	private int healthStage() {
		float health = HP / (float)HT;
		return health <= 0.2f ? 3 : health <= 0.4f ? 2 : health <= 0.6f ? 1 : 0;
	}

	private void speakStages() {
		if (HP <= 0 || !isAlive()) return;
		int stage = healthStage();
		while (spokenStage < stage) {
			for (String key : STAGE_LINES[spokenStage]) {
				GLog.newLine();
				GLog.w( Messages.get( this, key ) );
			}
			spokenStage++;
		}
	}

	private static final String SPOKEN_STAGE = "spoken_stage";
	private static final String FINALE_PENDING = "finale_pending";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FINALE_PENDING, finalePending );
		bundle.put( SPOKEN_STAGE, spokenStage );
	}

	//after loading a game the boss health bar needs to be set again
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		finalePending = bundle.getBoolean( FINALE_PENDING );
		spokenStage = bundle.getInt( SPOKEN_STAGE );
		if (finalePending) deathMarked = true;
		//health 0 without a finale waiting: it was saved in the middle of the finale, which is skipped
		if (HP <= 0 && !finalePending) {
			deathMarked = true;
			skipFinale = true;
		}
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}
}
