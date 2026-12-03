package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * The Sword (Magic Sword): boss of the boss2 floor. It is made when the hero touches the
 * SwordImage on the altar.
 *
 * At full health it deals 5 damage, moves 2 cells per turn and attacks twice per turn. It gets
 * weaker as its health goes down, and is at its weakest (1 damage, 1 cell and 1 attack per 2
 * turns) with 10% health left. Every attack that lands has a 40% chance
 * to make the hero bleed (starting at 3 damage). When the hero parries one of its attacks, the
 * sword is knocked 1 cell back, like a roll.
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

	//the hero parried an attack: the sword is knocked 1 cell back, away from the hero. Same
	// movement as the hero's roll: a flat, fast slide, the position changes at once.
	@Override
	public void onParried( Char defender ) {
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

	//after loading a game the boss health bar needs to be set again
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}
}
