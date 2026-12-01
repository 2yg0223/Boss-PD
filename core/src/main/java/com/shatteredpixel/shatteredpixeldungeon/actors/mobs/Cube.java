package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CubeSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * The Cube: boss of the boss2 floor.
 * PLACEHOLDER for now: body + the charge attack, stats and timings are temporary.
 *
 * The body is 3x3 cells, numbered 1-9 from the left, row by row, and 'pos' is the centre (5):
 *   1 2 3
 *   4 5 6
 *   7 8 9
 * Cells 2, 4, 5, 6, 8 (the + shape) are the foresight talisman part, cells 1, 3, 7, 9 are
 * throwing stones. The hitbox is all 9 cells: anything that hits one of them hits the Cube.
 *
 * It sleeps (does nothing) until it is hit once. That first hit deals no damage: a red "!" shows
 * above it and the log says it woke up. From then on it charges, over and over:
 *
 * - it looks at where the hero stands and picks one of up, down, left, right (see chooseCharge)
 * - the direction is locked and the 3 wide lane it will sweep is shown (red) for a few turns
 *   (the dealtime: the hero can leave the lane)
 * - it flies along the lane until the wall, hitting whoever is still in it (fixed damage,
 *   ignores armor, cripples)
 * - recovery for a few turns, then the next charge right away (no waiting)
 * The dealtime and the recovery are long at first and get shorter with every charge, down to a
 * fixed minimum (see WARN_START and the other constants).
 */
public class Cube extends Mob {

	{
		spriteClass = CubeSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 0;

		properties.add(Property.BOSS);
		properties.add(Property.IMMOVABLE);

		//it never uses the normal mob AI (act() is its own), this is only to look idle
		state = PASSIVE;
	}

	//TEMPORARY numbers
	//It starts slow and gets faster with every charge, until it reaches the *_MIN values and stays there.
	// WARN: from the moment the lane is shown to the charge. RECOVER: after the charge, doing nothing.
	// Each charge takes one turn off both, until the minimum.
	private static final int WARN_START = 4, WARN_MIN = 2;
	private static final int RECOVER_START = 4, RECOVER_MIN = 2;
	//no waiting between recovery and the next charge
	private static final int IDLE_TURNS = 0;
	private static final int FIRST_DELAY = 0;     //waiting after waking up, before the first charge
	private static final int CHARGE_DAMAGE = 15;
	private static final float CRIPPLE_TURNS = 3f;
	private static final float DASH_TIME_PER_CELL = 0.04f;

	private static final int UP = 0, DOWN = 1, LEFT = 2, RIGHT = 3;
	private static final int[] DX = { 0, 0, -1, 1 };
	private static final int[] DY = { -1, 1, 0, 0 };

	private static final int PH_IDLE = 0, PH_WARN = 1, PH_RECOVER = 2;

	//false until the first hit
	private boolean activated = false;
	private int phase = PH_IDLE;
	private int counter = 0;
	//the locked charge: direction, number of cells it flies, the cells of the lane it sweeps
	private int dir = -1;
	private int dashSteps = 0;
	private int[] lane = null;
	//how many charges it has done (it gets faster with it)
	private int charges = 0;

	private int warnTurns() {
		return Math.max( WARN_MIN, WARN_START - charges );
	}

	private int recoverTurns() {
		return Math.max( RECOVER_MIN, RECOVER_START - charges );
	}

	/* waking up */

	//the first hit does nothing to its HP, it only wakes it up
	@Override
	public void damage( int dmg, Object src ) {
		if (!activated) {
			activate();
			return;
		}
		super.damage( dmg, src );
	}

	private void activate() {
		activated = true;
		phase = PH_IDLE;
		counter = FIRST_DELAY;

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEGATIVE, "!" );
		}
		GLog.n( Messages.get( this, "signal" ) );
		GLog.n( Messages.get( this, "activate" ) );

		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}

	/* turns */

	@Override
	public boolean act() {
		if (!activated || Dungeon.hero == null || !Dungeon.hero.isAlive()) {
			spend( TICK );
			return true;
		}

		//CC: the charge is cancelled
		if (paralysed > 0) {
			phase = PH_IDLE;
			counter = IDLE_TURNS;
			lane = null;
			spend( TICK );
			return true;
		}

		switch (phase) {
			case PH_IDLE:
				if (counter > 0) {
					counter--;
				} else if (chooseCharge( Dungeon.hero )) {
					int warn = warnTurns();
					showLane( warn );
					phase = PH_WARN;
					counter = warn - 1;
				} else {
					//no way to fly anywhere, try again next turn
					counter = 1;
				}
				break;

			case PH_WARN:
				if (counter > 0) {
					counter--;
				} else {
					charge();
					charges++;
					phase = PH_RECOVER;
					counter = recoverTurns();
				}
				break;

			default: //PH_RECOVER
				counter--;
				if (counter <= 0) {
					phase = PH_IDLE;
					counter = IDLE_TURNS;
				}
				break;
		}

		spend( TICK );
		return true;
	}

	/* choosing the direction */

	//The 3 cells at the front of the body after it has flown 'k' cells in direction 'd' (k >= 1),
	// written to out[0..2]. False if one of them is outside the map or a wall.
	private boolean frontCells( int d, int k, int[] out ) {
		Level level = Dungeon.level;
		int w = level.width(), h = level.height();
		int ex = pos % w + DX[d] * (k + 1);
		int ey = pos / w + DY[d] * (k + 1);
		//the line of the front is perpendicular to the direction
		int px = DX[d] != 0 ? 0 : 1;
		int py = DX[d] != 0 ? 1 : 0;

		boolean free = true;
		for (int s = -1; s <= 1; s++) {
			int x = ex + px * s, y = ey + py * s;
			if (x < 0 || y < 0 || x >= w || y >= h) {
				out[s + 1] = -1;
				free = false;
				continue;
			}
			int c = x + y * w;
			out[s + 1] = c;
			if (!level.passable[c] || level.solid[c]) free = false;
		}
		return free;
	}

	//how many cells it can fly in direction d before the front meets a wall
	private int stepsFor( int d ) {
		int[] cells = new int[3];
		int n = 0;
		while (frontCells( d, n + 1, cells )) {
			n++;
		}
		return n;
	}

	private int[] laneFor( int d, int n ) {
		int[] result = new int[n * 3];
		int[] cells = new int[3];
		for (int k = 1; k <= n; k++) {
			frontCells( d, k, cells );
			System.arraycopy( cells, 0, result, (k - 1) * 3, 3 );
		}
		return result;
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) {
			if (c == cell) return true;
		}
		return false;
	}

	//Picks the direction (up, down, left, right) and locks it. Directions blocked by a wall are out.
	// 1. If some direction sweeps a lane that the target stands in, pick one of those (random if
	//    several).
	// 2. Otherwise pick the direction that ends closest to the target (random on a tie).
	private boolean chooseCharge( Char target ) {
		int w = Dungeon.level.width();
		int tx = target.pos % w, ty = target.pos / w;
		int cx = pos % w, cy = pos / w;

		ArrayList<Integer> hitting = new ArrayList<>();
		ArrayList<Integer> closest = new ArrayList<>();
		int bestDist = Integer.MAX_VALUE;

		int[] steps = new int[4];
		int[][] lanes = new int[4][];
		for (int d = 0; d < 4; d++) {
			steps[d] = stepsFor( d );
			if (steps[d] == 0) continue;
			lanes[d] = laneFor( d, steps[d] );

			if (contains( lanes[d], target.pos )) {
				hitting.add( d );
			}

			int fx = cx + DX[d] * steps[d], fy = cy + DY[d] * steps[d];
			int dist = (fx - tx) * (fx - tx) + (fy - ty) * (fy - ty);
			if (dist < bestDist) {
				bestDist = dist;
				closest.clear();
				closest.add( d );
			} else if (dist == bestDist) {
				closest.add( d );
			}
		}

		ArrayList<Integer> pool = !hitting.isEmpty() ? hitting : closest;
		if (pool.isEmpty()) return false;

		dir = pool.get( Random.Int( pool.size() ) );
		dashSteps = steps[dir];
		lane = lanes[dir];
		return true;
	}

	//the lane stays marked (yellow) until the charge
	private void showLane( int warnTurns ) {
		float warning = warnTurns * TICK;
		for (int cell : lane) {
			TargetedCell mark = GameScene.targetedCell( cell, warning );
			if (mark != null) {
				//red = can't be parried
				mark.tint = 0xFF0000;
				mark.hardlight( 0xFF0000 );
			}
		}
		if (Dungeon.hero != null) {
			Dungeon.hero.interrupt();
		}
	}

	/* the charge */

	private void charge() {
		if (lane == null || dir < 0) return;

		//everything still in the lane is hit, once
		ArrayList<Char> victims = new ArrayList<>();
		for (int cell : lane) {
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != this && ch.isAlive() && ch.alignment != alignment
					&& !victims.contains( ch )) {
				victims.add( ch );
			}
		}
		for (Char ch : victims) {
			if (attack( ch ) && ch.isAlive()) {
				Buff.prolong( ch, Cripple.class, CRIPPLE_TURNS );
			}
		}

		//fly to the wall
		int w = Dungeon.level.width();
		pos += (DX[dir] + DY[dir] * w) * dashSteps;
		if (sprite instanceof CubeSprite) {
			((CubeSprite)sprite).dash( pos, Math.max( 0.15f, dashSteps * DASH_TIME_PER_CELL ) );
		} else if (sprite != null) {
			sprite.place( pos );
		}

		//whoever survived and is now inside the body is pushed out
		for (Char ch : Actor.chars()) {
			if (ch != this && ch.isAlive() && occupies( ch.pos )) {
				int dest = freeCellNear( ch );
				if (dest != -1) shoveTo( ch, dest );
			}
		}

		lane = null;
		dir = -1;
	}

	//the free cell closest to 'ch', just outside the body (or further)
	private int freeCellNear( Char ch ) {
		Level level = Dungeon.level;
		int w = level.width(), h = level.height();
		int cx = pos % w, cy = pos / w;
		for (int r = 2; r <= 12; r++) {
			int best = -1, bestDist = Integer.MAX_VALUE;
			for (int y = cy - r; y <= cy + r; y++) {
				for (int x = cx - r; x <= cx + r; x++) {
					if (Math.max( Math.abs( x - cx ), Math.abs( y - cy ) ) != r) continue;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = x + y * w;
					if (!level.passable[c] || level.solid[c] || level.pit[c]
							|| Actor.findChar( c ) != null) continue;
					int d = level.distance( c, ch.pos );
					if (d < bestDist) {
						bestDist = d;
						best = c;
					}
				}
			}
			if (best != -1) return best;
		}
		return -1;
	}

	private void shoveTo( final Char ch, final int dest ) {
		final int initialPos = ch.pos;
		Actor.add( new Pushing( ch, initialPos, dest, 0.2f, new Callback() {
			@Override
			public void call() {
				if (initialPos != ch.pos || Actor.findChar( dest ) != null) {
					ch.sprite.place( ch.pos );
					return;
				}
				int oldPos = ch.pos;
				ch.pos = dest;
				if (Dungeon.level.map[oldPos] == Terrain.OPEN_DOOR) {
					Door.leave( oldPos );
				}
				Dungeon.level.occupyCell( ch );
				if (ch == Dungeon.hero) {
					Dungeon.observe();
					GameScene.updateFog();
				}
			}
		} ) );
	}

	/* attack values */

	//the charge can't be parried
	@Override
	public boolean canBeParried() {
		return false;
	}

	@Override
	public int damageRoll() {
		return CHARGE_DAMAGE;
	}

	@Override
	public int attackSkill( Char target ) {
		//every charge hits: only the hero's evasion and parry can stop it
		return INFINITE_ACCURACY;
	}

	//ignores all armor
	@Override
	public float armorPenetration( Char defender ) {
		return 1f;
	}

	/* saving */

	private static final String ACTIVATED_KEY = "activated";
	private static final String PHASE_KEY = "phase";
	private static final String COUNTER_KEY = "counter";
	private static final String DIR_KEY = "dir";
	private static final String STEPS_KEY = "dash_steps";
	private static final String LANE_KEY = "lane";
	private static final String CHARGES_KEY = "charges";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ACTIVATED_KEY, activated );
		bundle.put( PHASE_KEY, phase );
		bundle.put( COUNTER_KEY, counter );
		bundle.put( DIR_KEY, dir );
		bundle.put( STEPS_KEY, dashSteps );
		bundle.put( CHARGES_KEY, charges );
		if (lane != null) {
			bundle.put( LANE_KEY, lane );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		activated = bundle.getBoolean( ACTIVATED_KEY );
		phase = bundle.getInt( PHASE_KEY );
		counter = bundle.getInt( COUNTER_KEY );
		dir = bundle.contains( DIR_KEY ) ? bundle.getInt( DIR_KEY ) : -1;
		dashSteps = bundle.getInt( STEPS_KEY );
		charges = bundle.getInt( CHARGES_KEY );
		lane = bundle.contains( LANE_KEY ) ? bundle.getIntArray( LANE_KEY ) : null;
		//a lock that did not survive: start over
		if (phase == PH_WARN && (lane == null || lane.length == 0 || dir < 0)) {
			phase = PH_IDLE;
			counter = IDLE_TURNS;
			lane = null;
		}
		if (activated && !BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}

	//the 8 cells around the centre
	@Override
	public int[] bodyCells() {
		if (Dungeon.level == null) return null;
		int w = Dungeon.level.width();
		return new int[]{
				pos - w - 1, pos - w, pos - w + 1,
				pos - 1,              pos + 1,
				pos + w - 1, pos + w, pos + w + 1 };
	}

	//true if the whole 3x3 body fits around 'centre': inside the map, walkable and empty
	public static boolean canStandAt( Level level, int centre ) {
		int w = level.width();
		int cx = centre % w, cy = centre / w;
		if (cx < 1 || cy < 1 || cx > w - 2 || cy > level.height() - 2) return false;

		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int c = centre + dx + dy * w;
				if (!level.passable[c] || level.solid[c] || level.avoid[c] || level.pit[c]
						|| Actor.findChar( c ) != null) {
					return false;
				}
			}
		}
		return true;
	}
}
