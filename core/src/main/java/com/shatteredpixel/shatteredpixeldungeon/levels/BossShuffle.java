package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Knight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LabRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SwordImage;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

/**
 * Boss-only dungeon: every floor is a boss floor, and the order of the bosses is
 * shuffled once per seed.
 */
public class BossShuffle {

	//number of boss floors in a run (temporary: the 5 vanilla bosses)
	// = number of sets, as every boss comes with its own set of floors
	public static final int BOSS_COUNT = 5;

	//Floors come in sets of 3 that belong together: clear -> reward -> boss.
	// (the hint and the counter item given in a set are for the boss of that same set)
	// Inside a set the hero can walk freely between its floors. The way up from the clear
	// floor (back to the boss floor of the previous set) stays open only until the hero has
	// made the choice there (see ClearLevel), so sets don't connect backwards after that.
	//The depth stays the plain floor number: 0 = start floor, then
	// 1,2,3 = set 1 (clear, reward, boss), 4,5,6 = set 2, ... up to TOTAL_FLOORS.
	public static final int SET_SIZE = 3;
	public static final int ROLE_CLEAR = 0;
	public static final int ROLE_REWARD = 1;
	public static final int ROLE_BOSS = 2;
	public static final int TOTAL_FLOORS = BOSS_COUNT * SET_SIZE;

	//true for the floors that belong to a set (not the start floor, not the dead end)
	public static boolean isSetFloor( int depth ) {
		return depth >= 1 && depth <= TOTAL_FLOORS;
	}

	//number of the set (1-based) the floor belongs to; 0 for floors outside the sets
	public static int setOf( int depth ) {
		return isSetFloor( depth ) ? (depth - 1) / SET_SIZE + 1 : 0;
	}

	//ROLE_BOSS / ROLE_CLEAR / ROLE_REWARD; -1 for floors outside the sets
	public static int roleOf( int depth ) {
		return isSetFloor( depth ) ? (depth - 1) % SET_SIZE : -1;
	}

	//the depth of the given floor of a set (setNumber is 1-based)
	public static int depthOf( int setNumber, int role ) {
		return (setNumber - 1) * SET_SIZE + role + 1;
	}

	//false: boss floors are generated with no mobs at all (no bosses, no NPCs),
	//and with their exits already open, so that the floor order can be tested.
	public static final boolean SPAWN_MOBS = false;

	//false: no level feelings (chasm, water, grass, dark, large, traps, secrets, and the ones
	// from trinkets) on any floor. Set to true to bring the random feelings back.
	public static final boolean LEVEL_FEELINGS = false;

	//true: the order of the boss floors is shuffled per seed.
	//false (for now): the floors always come in order, boss1, boss2, ... boss5, whatever the seed.
	public static final boolean SHUFFLE_ORDER = false;

	//seed-based order of the bosses, e.g. {3, 0, 4, 1, 2}. Same seed -> same order.
	//With SHUFFLE_ORDER off it is always {0, 1, 2, 3, 4}.
	public static int[] order() {
		int[] order = new int[BOSS_COUNT];
		for (int i = 0; i < BOSS_COUNT; i++) {
			order[i] = i;
		}

		//the "test" seed always keeps the order the bosses were made in
		if (SHUFFLE_ORDER && !Dungeon.isTestSeed()) {
			//offset the seed so this doesn't mirror other seed uses
			Random.pushGenerator( Dungeon.seed + 7 );
				Random.shuffle( order );
			Random.popGenerator();
		}

		return order;
	}

	//TEMPORARY (to check that updates install over old builds):
	// remains right next to the way down of floor 0 (start room), holding 2 random potions.
	// Looks for the closest free cell around the exit, starting at 1 tile away.
	public static void placeFirstFloorRemains( Level level ) {
		LevelTransition exit = level.getTransition( LevelTransition.Type.REGULAR_EXIT );
		if (exit == null) return;

		int cell = -1;
		for (int r = 1; r <= 6 && cell == -1; r++) {
			for (int y = exit.top - r; y <= exit.bottom + r && cell == -1; y++) {
				for (int x = exit.left - r; x <= exit.right + r; x++) {
					//only the ring that is exactly r tiles away from the exit
					if (x != exit.left - r && x != exit.right + r
							&& y != exit.top - r && y != exit.bottom + r) continue;
					if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) continue;

					int c = x + y * level.width();
					if (isFreeForRemains( level, c, x, y )) {
						cell = c;
						break;
					}
				}
			}
		}
		if (cell == -1) return;

		//separate generator so this doesn't disturb anything else
		Random.pushGenerator( Dungeon.seedCurDepth() + 3 );
			Heap heap = level.drop( Generator.randomUsingDefaults( Generator.Category.POTION ), cell );
			level.drop( Generator.randomUsingDefaults( Generator.Category.POTION ), cell );
			heap.type = Heap.Type.SKELETON;
		Random.popGenerator();
	}

	private static boolean isFreeForRemains( Level level, int c, int x, int y ) {
		if (!level.passable[c] || level.solid[c] || level.avoid[c] || level.water[c]) return false;
		if (level.heaps.get( c ) != null || level.findMob( c ) != null) return false;

		int terrain = level.map[c];
		if (terrain == Terrain.ENTRANCE || terrain == Terrain.EXIT
				|| terrain == Terrain.LOCKED_EXIT || terrain == Terrain.UNLOCKED_EXIT) return false;

		//never on top of any stairs/transition
		Point p = new Point( x, y );
		for (LevelTransition t : level.transitions) {
			if (t.inside( p )) return false;
		}
		return true;
	}

	//depth is 1-based, see the sets above. Only valid for floors of a set (isSetFloor)
	public static Level levelForDepth( int depth ) {
		switch (roleOf( depth )) {
			case ROLE_CLEAR:
				return new ClearLevel();
			case ROLE_REWARD:
				return new RewardLevel();
			default:
				return bossLevelOfSet( setOf( depth ) );
		}
	}

	//the boss floor of the given set (1-based); the bosses of the sets are in the shuffled order
	public static Level bossLevelOfSet( int setNumber ) {
		switch (order()[setNumber - 1]) {
			//all five floors share Tengu's phase-2 room (BossArenaLevel),
			// each with the look of a region: sewers, prison, caves, city, demon halls
			case 0: default:
				return new Boss1Level();       //boss1: sewers (the Knight comes later)
			case 1:
				return new Boss2Level();       //boss2: prison
			case 2:
				return new Boss3Level();       //boss3: caves
			case 3:
				return new Boss4Level();       //boss4: city
			case 4:
				return new Boss5Level();       //boss5: demon halls
		}
	}

	//TEMPORARY hint text: the name of the boss of the given set (1-based). boss4 and boss5 have no boss yet.
	public static String bossNameOfSet( int setNumber ) {
		switch (order()[setNumber - 1]) {
			case 0: default:
				return Messages.get( Knight.class, "name" );
			case 1:
				return Messages.get( SwordImage.class, "name" );
			case 2:
				return Messages.get( LabRat.class, "name" );
			case 3: case 4:
				return "???";
		}
	}
}
