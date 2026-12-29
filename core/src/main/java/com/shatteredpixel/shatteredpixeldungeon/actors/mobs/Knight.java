package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Parrying;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.BossArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.KnightSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * The Knight: boss of the boss1 floor.
 * PLACEHOLDER for now. Stats below are temporary. Name and description are in the
 * messages files.
 *
 * Behaviour: it is awake from the start (no sleeping effect) but stands still. For the
 * first 3 turns it shows "..." above its head, once per turn, then it starts chasing the hero.
 */
public class Knight extends Mob {

	{
		spriteClass = KnightSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 5;

		properties.add(Property.BOSS);

		//not asleep (that would show the sleeping effect), just standing still for now
		state = PASSIVE;
	}

	//0 = the opening cutscene has not played yet
	private static final int INTRO_TURNS = 1;
	private int introTurns = 0;

	//vibrate on the turn right before the strike: the next time the knight acts it strikes
	private void updateVibration() {
		if (sprite instanceof KnightSprite) {
			boolean strikeNext = slamCells != null && paralysed <= 0
					&& (slamStep == 2 || (slamStep == 1 && (slamKind == KIND_THRUST || slamQuick)));
			((KnightSprite)sprite).vibrate( strikeNext );
		}
	}

	//Set when a game is loaded that was saved in the middle of a cutscene: the scene is skipped
	// on the knight's next turn (see restoreFromBundle)
	private boolean skipIntro = false;
	private boolean skipFinale = false;

	@Override
	public boolean act() {
		if (skipFinale) {
			//the death scene is skipped: it just dies
			skipFinale = false;
			deathMarked = false;
			die( this );
			return true;
		}
		if (skipIntro) {
			//the opening scene is skipped: the doors are locked and the fight starts
			skipIntro = false;
			if (Dungeon.level instanceof BossArenaLevel) {
				((BossArenaLevel)Dungeon.level).lockDoors();
			}
			state = HUNTING;
			target = Dungeon.hero.pos;
			if (!BossHealthBar.isAssigned()) {
				BossHealthBar.assignBoss( this );
			}
		}
		if (finalePending) {
			finalePending = false;
			runFinale();
			//the death scene ends the turn itself with next()
			return false;
		}
		boolean result = knightAct();
		updateVibration();
		return result;
	}

	//true once the hero is inside the round room. On any other kind of floor there is no
	// corridor to wait for, so it counts as inside.
	private boolean heroInArena() {
		if (Dungeon.hero == null) return false;
		if (!(Dungeon.level instanceof BossArenaLevel)) return true;
		return ((BossArenaLevel)Dungeon.level).inArena( Dungeon.hero.pos );
	}

	private boolean knightAct() {
		if (state == PASSIVE && introTurns == 0 && heroInArena()) {
			//the hero stepped into the round room: the opening cutscene (ends with next())
			introTurns = INTRO_TURNS;
			runIntro();
			return false;
		}

		//pattern 1 is already running
		if (slamStep > 0) {
			if (state != HUNTING) {
				//something broke it off, so drop the pattern
				slamStep = 0;
				slamCells = null;
			} else if (paralysed > 0) {
				//CC: the pattern is reset, and the normal code spends the turn
				slamStep = 0;
				slamCells = null;
				return super.act();
			} else {
				return slamTurn();
			}
		}

		//start a pattern when the hero is close enough. Right after a thrust the next pattern
		// is started whatever the distance (see startSlam for what changes then)
		boolean chained = chainNext;
		chainNext = false;
		if (state == HUNTING && paralysed <= 0) {
			Char target = chained ? chainTarget() : slamTarget();
			if (target != null && startSlam( target, chained )) {
				return true;
			}
		}

		return super.act();
	}

	//---- Cutscenes (real time: nothing else acts until they end with next()) ----
	private static final float LINE_GAP = 1.2f;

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

	//text above its head (new texts push the older ones up, like the log)
	private void say( int color, String key ) {
		if (sprite != null) {
			sprite.showStatus( color, Messages.get( this, key ) );
		}
	}

	private void viewOn( Char ch ) {
		if (Camera.main != null && ch != null && ch.sprite != null) {
			Camera.main.panFollow( ch.sprite, 20f );
		}
	}

	//opening: the view goes to the knight at once and the doors lock
	private void runIntro() {
		//the hero stands still during the scene (no walking animation)
		Cutscene.freezeHero();
		if (Dungeon.level instanceof BossArenaLevel) {
			((BossArenaLevel)Dungeon.level).lockDoors();
		}
		viewOn( this );

		if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "..." );
		later( LINE_GAP, new Runnable() {
			@Override
			public void run() {
				say( CharSprite.WARNING, "say_chase1" );
				GLog.newLine();
				GLog.w( Messages.get( Knight.this, "chase1" ) );
				later( LINE_GAP, new Runnable() {
					@Override
					public void run() {
						say( CharSprite.WARNING, "say_chase2" );
						GLog.newLine();
						GLog.w( Messages.get( Knight.this, "chase2" ) );
						later( LINE_GAP, new Runnable() {
							@Override
							public void run() {
								if (sprite != null) sprite.showStatus( CharSprite.NEGATIVE, "!" );
								say( CharSprite.NEGATIVE, "say_chase3" );
								GLog.newLine();
								GLog.n( Messages.get( Knight.this, "chase3" ) );
								later( LINE_GAP, new Runnable() {
									@Override
									public void run() {
										//the fight starts
										state = HUNTING;
										target = Dungeon.hero.pos;
										if (!BossHealthBar.isAssigned()) {
											BossHealthBar.assignBoss( Knight.this );
										}
										viewOn( Dungeon.hero );
										spend( TICK );
										next();
									}
								} );
							}
						} );
					}
				} );
			}
		} );
	}

	//---- Death scene ----
	//At health 0 it doesn't die at once. The last hit throws the knight and the hero 1 cell back
	// each (if one of them can't move, the other goes 2 cells), then it speaks, walks 1 cell
	// toward the hero twice, and dies.
	private boolean finalePending = false;

	private boolean canStep( Char ch, int dx, int dy, int steps ) {
		if (ch.rooted || ch.properties().contains( Char.Property.IMMOVABLE )) return false;
		int w = Dungeon.level.width();
		int x = ch.pos % w + dx * steps;
		int y = ch.pos / w + dy * steps;
		if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) return false;
		int cell = x + y * w;
		return Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell] && Actor.findChar( cell ) == null;
	}

	private void knockBothBack( Char hero ) {
		int w = Dungeon.level.width();
		int dx = Integer.signum( pos % w - hero.pos % w );
		int dy = Integer.signum( pos / w - hero.pos / w );
		if (dx == 0 && dy == 0) return;

		boolean knightFree = canStep( this, dx, dy, 1 );
		boolean heroFree = canStep( hero, -dx, -dy, 1 );
		int knightDist = knightFree ? (heroFree ? 1 : 2) : 0;
		int heroDist = heroFree ? (knightFree ? 1 : 2) : 0;
		if (knightDist > 0) pushToward( this, pos % w + dx * knightDist, pos / w + dy * knightDist, knightDist, 0.2f );
		if (heroDist > 0) pushToward( hero, hero.pos % w - dx * heroDist, hero.pos / w - dy * heroDist, heroDist, 0.2f );
	}

	//the knight and the hero stand still (idle pose, no vibration)
	private void stillForScene() {
		Cutscene.freeze( this );
		if (sprite instanceof KnightSprite) {
			((KnightSprite)sprite).vibrate( false );
		}
		Cutscene.freezeHero();
	}

	private void beginFinale() {
		stillForScene();
		HP = 0;
		//alive although its health is 0, until the death scene is over
		deathMarked = true;
		finalePending = true;
		slamStep = 0;
		slamCells = null;
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			knockBothBack( Dungeon.hero );
		}
	}

	//turns the sprite toward somebody (left or right)
	private void faceHero( Char who ) {
		if (sprite != null && who != null) {
			sprite.turnTo( pos, who.pos );
		}
	}

	//one cell straight toward the hero (the same line it was thrown back along); nothing if
	// that cell is not free
	private void stepToHero() {
		Char hero = Dungeon.hero;
		int w = Dungeon.level.width();
		int dx = Integer.signum( hero.pos % w - pos % w );
		int dy = Integer.signum( hero.pos / w - pos / w );
		if (dx == 0 && dy == 0) return;
		int best = pos + dx + dy * w;
		if (best < 0 || best >= Dungeon.level.length()) return;
		if (!Dungeon.level.passable[best] || Dungeon.level.avoid[best] || Actor.findChar( best ) != null) return;
		int old = pos;
		pos = best;
		if (Dungeon.level.map[old] == Terrain.OPEN_DOOR) Door.leave( old );
		Dungeon.level.occupyCell( this );
		//a flat slide, without the walking animation
		if (sprite != null) sprite.jump( old, best, 0, 0.3f, null );
	}

	private void runFinale() {
		//nobody keeps a walking animation or the shaking of an attack during the death scene
		stillForScene();
		viewOn( this );
		//it looks at the hero all through the death scene
		faceHero( Dungeon.hero );
		later( 0.6f, new Runnable() {
			@Override
			public void run() {
				say( CharSprite.NEGATIVE, "say_death1" );
				GLog.newLine();
				GLog.n( Messages.get( Knight.this, "death1" ) );
				later( LINE_GAP, new Runnable() {
					@Override
					public void run() {
						stepToHero();
						if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "..." );
						later( LINE_GAP, new Runnable() {
							@Override
							public void run() {
								say( CharSprite.WARNING, "say_death2" );
				GLog.newLine();
				GLog.w( Messages.get( Knight.this, "death2" ) );
								later( LINE_GAP, new Runnable() {
									@Override
									public void run() {
										stepToHero();
										if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "..." );
										later( LINE_GAP, new Runnable() {
											@Override
											public void run() {
												say( CharSprite.WARNING, "say_death3" );
				GLog.newLine();
				GLog.w( Messages.get( Knight.this, "death3" ) );
												later( LINE_GAP + 0.3f, new Runnable() {
													@Override
													public void run() {
														endFinale();
													}
												} );
											}
										} );
									}
								} );
							}
						} );
					}
				} );
			}
		} );
	}

	//however it dies, the doors open again
	@Override
	public void die( Object src ) {
		if (Dungeon.level instanceof BossArenaLevel) {
			((BossArenaLevel)Dungeon.level).unlockDoors();
		}
		super.die( src );
	}

	private void endFinale() {
		deathMarked = false;
		viewOn( Dungeon.hero );
		die( this );
		next();
	}

	/* Pattern 1: slam forward  /  Pattern 2: sweep
	 * Both use the same turns, only the cells that get hit are different. The pattern is
	 * picked at random when it starts.
	 *
	 * turn 1: sword goes up, the direction is locked and the line is shown
	 * turn 2: holding
	 * turn 3: strike on the locked line
	 * turn 4: recovery (does nothing)
	 * turn 5: recovery (does nothing)
	 * turn 6: chasing again
	 *
	 * Pattern 3: thrust. Same line as the slam, but without the waiting and the recovery:
	 * turn 1: warning (direction locked), turn 2: strike. There is no recovery, so the next
	 * pattern starts right after it (never another thrust in a row), whatever the distance.
	 * That next pattern (slam or sweep) strikes right after its 1 turn warning (no holding
	 * turn). Its recovery is the usual 2 turns.
	 */
	//armor penetration of each pattern (share of the defense that is ignored)
	private static final float SLAM_PENETRATION = 0.5f;
	private static final float SWEEP_PENETRATION = 0.7f;
	//the sweep when the hero tried to parry it
	private static final float SWEEP_PARRY_PENETRATION = 0.4f;
	private static final float THRUST_PENETRATION = 1f;

	//fixed damage of each pattern
	private static final int SLAM_DAMAGE = 10;
	private static final int SWEEP_DAMAGE = 15;
	private static final int THRUST_DAMAGE = 5;

	private static final int KIND_SLAM = 0;
	private static final int KIND_SWEEP = 1;
	private static final int KIND_THRUST = 2;

	//how close the target must be for the knight to start an attack (the line itself is SLAM_RANGE long)
	private static final int SLAM_TRIGGER = 2;
	private static final int SLAM_RANGE = 4;

	//pattern 2: a 90 degree fan whose centre is one cell behind the knight, radius 5 from that
	// centre. That way the cells to its left, right and front are hit (4 cells straight ahead).
	private static final float SWEEP_RADIUS = 5f;
	//a cell counts as inside the radius if its centre is within 0.5 cell of it
	private static final float SWEEP_REACH = SWEEP_RADIUS + 0.5f;
	private static final float SWEEP_BACK = 1f;
	private static final float SWEEP_COS = 0.70710678f; //cos(45), half of 90 degrees

	//0 = not in the pattern, 1-4 = the next turn to play (see slamTurn)
	private int slamStep = 0;
	//the locked cells that will be hit (pattern 1: the line, nearest first)
	private int[] slamCells = null;
	//the cell the knight was facing when the pattern started
	private int slamAim = -1;
	//which pattern is running (KIND_...)
	private int slamKind = KIND_SLAM;
	//the last pattern that was started was a thrust, so the next one can't be
	private boolean lastWasThrust = false;
	//a thrust just ended: the next pattern starts right away, whatever the distance
	private boolean chainNext = false;
	//the running pattern follows a thrust (no holding turn)
	private boolean slamQuick = false;
	//tutorial: the very first attack of the fight is always the slam (it can be parried, and it shows how slow the knight is)
	private boolean openingDone = false;
	//the pattern that was started last (-1 = none yet)
	private int lastKind = -1;
	private static final float REPEAT_CHANCE = 0.2f;

	//the enemy to aim at, whatever the distance (null if there is none)
	private Char chainTarget() {
		//after loading a saved game (or coming back to the floor) the field of view is still
		// empty until Char.act() runs, and chooseEnemy() needs it, so set it up first
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		Char target = chooseEnemy();
		if (target == null || !target.isAlive() || target.invisible > 0) return null;
		return target;
	}

	//the hero (or other enemy) if the knight should start the slam right now, else null
	private Char slamTarget() {
		Char target = chainTarget();
		if (target == null) return null;
		if (Dungeon.level.distance( pos, target.pos ) > SLAM_TRIGGER) return null;
		Ballistica sight = new Ballistica( pos, target.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID );
		if (sight.collisionPos == null || sight.collisionPos != target.pos) return null;
		return target;
	}

	//turn 1. 'chained' = it comes right after a thrust: then the strike comes right after the
	// warning (no holding turn), the recovery after it stays the same
	private boolean startSlam( Char target, boolean chained ) {
		//pick a pattern, but never a thrust right after a thrust
		int kind;
		if (!openingDone) {
			kind = KIND_SLAM;
		} else if (lastWasThrust) {
			//never a thrust right after a thrust: the other two are equally likely
			kind = Random.Int( 2 );
		} else {
			//the same pattern as the last one has a 20% chance, each other pattern 40%
			float roll = Random.Float();
			kind = -1;
			for (int k = 0; k < 3; k++) {
				roll -= (k == lastKind) ? REPEAT_CHANCE : (1f - REPEAT_CHANCE) / 2f;
				if (roll < 0) {
					kind = k;
					break;
				}
			}
			if (kind == -1) kind = KIND_SLAM; //rounding safety
		}

		int[] cells;
		if (kind == KIND_SWEEP) {
			cells = sweepCells( target.pos );
		} else {
			//the line goes toward the target and past it, up to SLAM_RANGE cells or the first wall
			Ballistica line = new Ballistica( pos, target.pos, Ballistica.STOP_SOLID );
			int len = Math.min( SLAM_RANGE, line.dist );
			cells = new int[Math.max( len, 0 )];
			for (int i = 0; i < len; i++) {
				cells[i] = line.path.get( i + 1 );
			}
		}
		if (cells.length == 0) return false;

		slamCells = cells;
		slamAim = target.pos;
		slamKind = kind;
		slamQuick = chained && kind != KIND_THRUST;
		openingDone = true;
		lastKind = kind;
		lastWasThrust = kind == KIND_THRUST;
		slamStep = 1;

		//warning stays up until the strike turn
		float warning = (kind == KIND_THRUST || slamQuick) ? TICK : 2 * TICK;
		//yellow warning = can be parried (slam, thrust), red = can't be parried (sweep)
		int warningColor = kind == KIND_SWEEP ? 0xFF0000 : 0xFFFF00;
		for (int cell : slamCells) {
			TargetedCell mark = GameScene.targetedCell( cell, warning );
			if (mark != null) {
				mark.tint = warningColor;
				mark.hardlight( warningColor );
			}
		}
		if (sprite != null) {
			sprite.turnTo( pos, slamAim );
			//stop the walking animation, so the attack can be told apart from a move
			sprite.idle();
		}
		if (Dungeon.hero != null) {
			Dungeon.hero.interrupt();
		}

		spend( TICK );
		return true;
	}

	//turns 2-5
	private boolean slamTurn() {
		switch (slamStep) {
			case 1:
				if (slamKind == KIND_THRUST) {
					//thrust, turn 2: strike, nothing after it
					slamStrike();
					slamStep = 0;
					slamCells = null;
					//the next pattern follows right away
					chainNext = true;
				} else if (slamQuick) {
					//right after a thrust: strike without holding, then the usual recovery
					slamStrike();
					slamStep = 3;
				} else {
					//turn 2: holding
					slamStep = 2;
				}
				break;
			case 2: //turn 3: strike
				slamStrike();
				slamStep = 3;
				break;
			case 3: //turn 4: recovery
				slamStep = 4;
				break;
			default: //turn 5: recovery, chasing again from the next turn
				slamStep = 0;
				slamCells = null;
				break;
		}
		spend( TICK );
		return true;
	}

	//true only while the sweep strikes: that attack can't be parried (see Char.canBeParried)
	private boolean strikingUnparryable = false;
	//the kind of the pattern while it strikes, -1 outside of the strike
	private int strikingKind = -1;

	@Override
	public boolean canBeParried() {
		return !strikingUnparryable;
	}

	private void slamStrike() {
		if (sprite != null && sprite.visible) {
			sprite.zap( slamAim );
		}
		strikingUnparryable = slamKind == KIND_SWEEP;
		strikingKind = slamKind;
		try {
			strikeCells();
		} finally {
			strikingUnparryable = false;
			strikingKind = -1;
		}
	}

	private void strikeCells() {
		for (int cell : slamCells) {
			//TEMPORARY effect: the white pixel burst of the paladin's Smite on every cell of the
			// attack, whether or not something is on it
			if (Dungeon.level.heroFOV[cell]) {
				burstAt( cell );
			}

			Char ch = Actor.findChar( cell );
			if (ch != null && ch != this && ch.isAlive() && ch.alignment != alignment) {
				//a hero that tried to parry the sweep (it can't be parried) is thrown
				boolean triedParry = strikingKind == KIND_SWEEP && ch.buff( Parrying.class ) != null;
				attack( ch );
				if (triedParry && ch.isAlive()) {
					//4 cells to the knight's right, the way the sweep's pixels fly
					int w = Dungeon.level.width();
					double fx = slamAim % w - pos % w, fy = slamAim / w - pos / w;
					pushChar( ch, -fy * SWEEP_BURST_SIDE, fx * SWEEP_BURST_SIDE, 4, 0.4f );
				}
			}
		}
	}

	//what happens when the hero parries a pattern (see Char.onParried)
	@Override
	public void onParried( Char defender ) {
		if (strikingKind == KIND_SLAM) {
			//pushed 1 cell back, away from the knight (fast at first, then slower)
			int w = Dungeon.level.width();
			pushChar( defender, slamAim % w - pos % w, slamAim / w - pos / w, 1, 0.2f );
		} else if (strikingKind == KIND_THRUST) {
			//the knight is stunned for 2 turns
			Paralysis.prolong( this, Paralysis.class, 2f );
			//from now on the knight is thrown off balance: every attack of the hero is a surprise attack
			brokenStance = true;
		}
	}

	//pushes a char up to 'dist' cells along the direction (dx, dy) (cell coordinates, y down),
	// stopping before walls, other chars and holes. The push is fast at first, then slows down.
	private void pushChar( Char ch, double dx, double dy, int dist, float duration ) {
		if (ch.rooted || ch.properties().contains( Char.Property.IMMOVABLE )) return;

		double len = Math.sqrt( dx * dx + dy * dy );
		if (len == 0) return;
		dx /= len;
		dy /= len;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		pushToward( ch, (int)Math.round( ch.pos % w + dx * dist ), (int)Math.round( ch.pos / w + dy * dist ), dist, duration );
	}

	//pushes up to 'dist' cells toward cell column tx, row ty (stops before walls, chars, holes)
	private void pushToward( Char ch, int tx, int ty, int dist, float duration ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		tx = Math.max( 0, Math.min( w - 1, tx ) );
		ty = Math.max( 0, Math.min( h - 1, ty ) );

		Ballistica trajectory = new Ballistica( ch.pos, tx + ty * w, Ballistica.WONT_STOP );
		int dest = ch.pos;
		for (int i = 1; i <= dist && i < trajectory.path.size(); i++) {
			int cell = trajectory.path.get( i );
			if (!Dungeon.level.passable[cell] || Dungeon.level.avoid[cell] || Actor.findChar( cell ) != null) {
				break;
			}
			dest = cell;
		}
		if (dest == ch.pos) return;

		final int newPos = dest;
		final int initialPos = ch.pos;
		final Char pushed = ch;
		Actor.add( new Pushing( ch, ch.pos, newPos, duration, new Callback() {
			@Override
			public void call() {
				if (initialPos != pushed.pos || Actor.findChar( newPos ) != null) {
					//something moved it before the push finished, cancel to be safe
					pushed.sprite.place( pushed.pos );
					return;
				}
				int oldPos = pushed.pos;
				pushed.pos = newPos;
				if (Dungeon.level.map[oldPos] == Terrain.OPEN_DOOR) {
					Door.leave( oldPos );
				}
				Dungeon.level.occupyCell( pushed );
				if (pushed == Dungeon.hero) {
					Dungeon.observe();
					GameScene.updateFog();
				}
			}
		} ) );
	}

	//which way the white pixels fly, depending on the pattern:
	// slam: every direction, sweep: to the knight's right side, thrust: toward the target
	private static final float BURST_CONE = 3.1415926f / 3f; //60 degrees
	//1 = to the knight's right, -1 = to its left
	private static final int SWEEP_BURST_SIDE = 1;

	private void burstAt( int cell ) {
		if (slamKind == KIND_SLAM) {
			Splash.at( cell, 0xFFFFFFFF, 10 );
			return;
		}

		int w = Dungeon.level.width();
		//cell coordinates have y going down, the same as the screen, like the particles
		float facing = (float)Math.atan2( slamAim / w - pos / w, slamAim % w - pos % w );
		float dir = slamKind == KIND_SWEEP
				? facing + SWEEP_BURST_SIDE * 3.1415926f / 2f
				: facing;
		Splash.at( DungeonTilemap.tileCenterToWorld( cell ), dir, BURST_CONE, 0xFFFFFFFF, 10 );
	}

	//pattern 2: the cells of the fan, locked toward 'aim'
	private int[] sweepCells( int aim ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int px = pos % w, py = pos / w;

		double dx = aim % w - px;
		double dy = aim / w - py;
		double len = Math.sqrt( dx * dx + dy * dy );
		if (len == 0) return new int[0];
		dx /= len;
		dy /= len;

		//centre of the fan: behind the knight
		double cx = px - dx * SWEEP_BACK;
		double cy = py - dy * SWEEP_BACK;

		ArrayList<Integer> cells = new ArrayList<>();
		int r = (int)Math.ceil( SWEEP_REACH ) + 1;
		for (int oy = -r; oy <= r; oy++) {
			for (int ox = -r; ox <= r; ox++) {
				int x = px + ox, y = py + oy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int cell = x + y * w;
				if (cell == pos || !Dungeon.level.insideMap( cell ) || Dungeon.level.solid[cell]) continue;

				//nothing behind the knight is hit (this also leaves out the fan's centre cell)
				if (ox * dx + oy * dy < -1e-6) continue;

				//the cells right next to the knight on its left, right and front are always hit
				boolean beside = Math.max( Math.abs( ox ), Math.abs( oy ) ) == 1;

				double vx = x - cx, vy = y - cy;
				double dist = Math.sqrt( vx * vx + vy * vy );
				boolean inFan = dist <= SWEEP_REACH + 1e-6
						&& vx * dx + vy * dy >= dist * SWEEP_COS - 1e-6;

				if (!beside && !inFan) continue;

				//nothing is hit through walls
				Ballistica los = new Ballistica( pos, cell, Ballistica.STOP_SOLID );
				int idx = los.path.indexOf( cell );
				if (idx < 0 || idx > los.dist) continue;

				cells.add( cell );
			}
		}

		int[] result = new int[cells.size()];
		for (int i = 0; i < result.length; i++) result[i] = cells.get( i );
		return result;
	}

	//the sound of a hit is the one of blunt weapons (mace, hammer)
	@Override
	public void hitSound( float pitch ) {
		Sample.INSTANCE.play( Assets.Sounds.HIT_CRUSH, 1, pitch );
	}

	@Override
	public float armorPenetration( Char defender ) {
		switch (strikingKind) {
			case KIND_SLAM:
				return SLAM_PENETRATION;
			case KIND_SWEEP:
				//lower if the hero tried to parry it
				return defender.buff( Parrying.class ) != null ? SWEEP_PARRY_PENETRATION : SWEEP_PENETRATION;
			case KIND_THRUST:
				return THRUST_PENETRATION;
			default:
				return 0f;
		}
	}

	//set when a thrust is parried, and it never wears off: from then on every attack of the hero is a surprise attack
	private boolean brokenStance = false;

	@Override
	public boolean surprisedBy( Char enemy, boolean attacking ) {
		if (brokenStance && enemy == Dungeon.hero && (!attacking || enemy.canSurpriseAttack())) {
			return true;
		}
		return super.surprisedBy( enemy, attacking );
	}

	//boss pd: burst resistance (method 2). Only physical attacks (hits from a character) are affected, since armor
	//cannot stop magic or damage over time. Hits of 5+ damage are reduced by a ratio that grows linearly,
	//from 0% at 4 damage up to 50% at 50 damage, and stays at 50% above that.
	private static final int RESIST_START = 4, RESIST_FULL = 50;
	private static final float RESIST_MAX = 0.5f;

	@Override
	public void damage( int dmg, Object src ) {
		if (src instanceof Char) {
			if (dmg > RESIST_START) {
				float ratio = Math.min( RESIST_MAX, RESIST_MAX * (dmg - RESIST_START) / (RESIST_FULL - RESIST_START) );
				dmg = (int)(dmg * (1f - ratio));
			}
		}
		//the last hit: the death scene starts instead of dying
		if (finalePending) return;
		if (dmg >= HP) {
			if (sprite != null) sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( HP ) );
			beginFinale();
			return;
		}
		super.damage( dmg, src );
	}

	@Override
	public int damageRoll() {
		//fixed damage for each pattern (before the hero's defense)
		switch (strikingKind) {
			case KIND_SLAM:   return SLAM_DAMAGE;
			case KIND_SWEEP:  return SWEEP_DAMAGE;
			case KIND_THRUST: return THRUST_DAMAGE;
			default:          return Random.NormalIntRange( 2, 6 );
		}
	}

	@Override
	public int attackSkill( Char target ) {
		//every attack hits: only the hero's roll (evasion) and parry (block) stop it
		return INFINITE_ACCURACY;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	@Override
	public void notice() {
		super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}

	private static final String INTRO_TURNS_KEY = "intro_turns";
	private static final String SLAM_STEP_KEY = "slam_step";
	private static final String SLAM_CELLS_KEY = "slam_cells";
	private static final String SLAM_AIM_KEY = "slam_aim";
	private static final String SLAM_KIND_KEY = "slam_kind";
	private static final String LAST_THRUST_KEY = "last_thrust";
	private static final String CHAIN_NEXT_KEY = "chain_next";
	private static final String OPENING_DONE_KEY = "opening_done";
	private static final String BROKEN_STANCE_KEY = "broken_stance";
	private static final String LAST_KIND_KEY = "last_kind";
	private static final String SLAM_QUICK_KEY = "slam_quick";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INTRO_TURNS_KEY, introTurns );
		bundle.put( SLAM_STEP_KEY, slamStep );
		bundle.put( SLAM_AIM_KEY, slamAim );
		bundle.put( SLAM_KIND_KEY, slamKind );
		bundle.put( LAST_THRUST_KEY, lastWasThrust );
		bundle.put( CHAIN_NEXT_KEY, chainNext );
		bundle.put( OPENING_DONE_KEY, openingDone );
		bundle.put( BROKEN_STANCE_KEY, brokenStance );
		bundle.put( LAST_KIND_KEY, lastKind );
		bundle.put( SLAM_QUICK_KEY, slamQuick );
		if (slamCells != null) {
			bundle.put( SLAM_CELLS_KEY, slamCells );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		introTurns = bundle.getInt( INTRO_TURNS_KEY );
		slamStep = bundle.getInt( SLAM_STEP_KEY );
		slamAim = bundle.contains( SLAM_AIM_KEY ) ? bundle.getInt( SLAM_AIM_KEY ) : -1;
		slamKind = bundle.getInt( SLAM_KIND_KEY );
		lastWasThrust = bundle.getBoolean( LAST_THRUST_KEY );
		chainNext = bundle.getBoolean( CHAIN_NEXT_KEY );
		openingDone = bundle.getBoolean( OPENING_DONE_KEY );
		brokenStance = bundle.getBoolean( BROKEN_STANCE_KEY );
		lastKind = bundle.contains( LAST_KIND_KEY ) ? bundle.getInt( LAST_KIND_KEY ) : -1;
		slamQuick = bundle.getBoolean( SLAM_QUICK_KEY );
		slamCells = bundle.contains( SLAM_CELLS_KEY ) ? bundle.getIntArray( SLAM_CELLS_KEY ) : null;
		if (slamCells == null || slamCells.length == 0 || slamAim < 0) {
			slamStep = 0;
			slamCells = null;
		}

		//A save in the middle of a cutscene would leave the knight stuck, so the scene is
		// skipped instead.
		if (HP <= 0) {
			//the death scene was running (health 0 until it is over)
			deathMarked = true;
			skipFinale = true;
		} else if (introTurns > 0 && state == PASSIVE) {
			//the opening scene was running (the fight starts when it is over)
			skipIntro = true;
		}
	}
}
