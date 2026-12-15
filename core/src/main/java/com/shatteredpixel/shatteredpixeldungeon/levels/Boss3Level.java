package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LabRat;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ParalyticDart;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * boss3 floor: the Lab Rat's laboratory. Caves look (for now).
 *
 * The map is drawn by hand, one character per cell (from the layout picture, 1 pixel = 1 cell):
 *   #  wall
 *   .  floor
 *   E  the way in            X  the way down
 *   R  the Lab Rat
 *   P  purple door (the rat breaks it in the opening scene)
 *   K  pink door   (the rat breaks it in the opening scene)
 *   O  orange door (its mechanism comes later)
 *   D  other doors
 *   M  floor: crossing this line starts the opening scene
 * Every door is locked. The 4 rooms get statue structures (see STRUCTURES).
 */
public class Boss3Level extends BossArenaLevel {

	{
		color1 = 0x534f3e;
		color2 = 0xb9d661;
	}

	private static final String[] LAYOUT = {
		"##############################",
		"##############################",
		"##############.X.#############",
		"##############...#############",
		"##############...#############",
		"##############...#############",
		"###############O##############",
		"##############...#############",
		"##############...#############",
		"##############...#############",
		"##############...#############",
		"#####........#...#........####",
		"#####........#...#........####",
		"#####.......RP...K........####",
		"#####........#...#........####",
		"#####........#...#........####",
		"######D#######...####D########",
		"#####..#######...####..#######",
		"#####..#######...####..#######",
		"#####..#######...####..#######",
		"######D#######...####D########",
		"#####.....................####",
		"#####.....................####",
		"########D#####MMM########D####",
		"########..####...#######..####",
		"########..####...#######..####",
		"########..####...#######..####",
		"########D#####...########D####",
		"#####........#...#........####",
		"#####........#...#........####",
		"#####........D...D........####",
		"#####........#...#........####",
		"#####........#...#........####",
		"##############...#############",
		"##############...#############",
		"##############...#############",
		"##############...#############",
		"##############.E.#############",
		"##############################",
		"##############################",
	};

	public static final int W = 30;
	public static final int H = 40;

	//cells used by the opening scene (they match the layout above)
	public static final int RAT_START   = 12 + 13 * W;   //right in front of the purple door
	public static final int PURPLE_DOOR = 13 + 13 * W;
	public static final int PINK_DOOR   = 17 + 13 * W;
	public static final int ORANGE_DOOR = 15 + 6 * W;
	//the row of the mint line: the scene starts once the hero is above it
	public static final int MINT_ROW = 23;

	private static int cell( int x, int y ) {
		return x + y * W;
	}

	@Override
	protected boolean build() {

		setSize( W, H );

		int entrance = -1, exit = -1;
		for (int y = 0; y < H; y++) {
			String row = LAYOUT[y];
			for (int x = 0; x < W; x++) {
				int c = cell( x, y );
				switch (row.charAt( x )) {
					case '#': default:
						map[c] = Terrain.WALL;
						break;
					case '.': case 'M': case 'R':
						map[c] = Terrain.EMPTY;
						break;
					case 'P': case 'K': case 'O': case 'D':
						map[c] = Terrain.LOCKED_DOOR;
						break;
					case 'E':
						map[c] = Terrain.ENTRANCE;
						entrance = c;
						break;
					case 'X':
						map[c] = Terrain.EXIT;
						exit = c;
						break;
				}
			}
		}
		if (entrance == -1 || exit == -1) return false;

		placeStructures();

		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		transitions.add( new LevelTransition( this, exit, LevelTransition.Type.REGULAR_EXIT ) );

		return true;
	}

	//---- Structures in the 4 rooms (statues for now) ----
	// There are 4 structures. Each room gets a different one, shuffled by the seed (the same seed
	// always gives the same rooms). They are drawn in the layout pictures as 8x5 grids (# = statue).
	//
	// The pictures show each structure 4 times: normal, flipped left-right, flipped up-down and
	// flipped both ways. Those are the 4 rooms, which are mirror images of each other across the
	// middle corridor and the middle row: the top-left room uses the normal one, the top-right
	// the left-right flip, the bottom-left the up-down flip, the bottom-right both. So here each
	// structure is written once (the top-left picture) and flipped in code.
	private static final String[][] STRUCTURES = {
		{	//structure 1
			"#####...",
			"#####...",
			"........",
			"....###.",
			"........",
		},
		{	//structure 2
			".......#",
			"#####..#",
			"........",
			"#####...",
			"........",
		},
		{	//structure 3
			"#.......",
			"#.......",
			"###.....",
			".....###",
			".....###",
		},
		{	//structure 4
			"###.....",
			"#.......",
			"#...#...",
			"....#..#",
			".......#",
		},
	};

	//the floor of each room (top-left corner of its 8x5 floor): top-left, top-right, bottom-left,
	// bottom-right
	private static final int ROOM_W = 8;
	private static final int ROOM_H = 5;
	private static final int[][] ROOMS = { {5, 11}, {18, 11}, {5, 28}, {18, 28} };

	//which structure (0-3) is in each room, in the order of ROOMS. Filled in by placeStructures.
	public static int[] roomStructure = new int[4];

	private void placeStructures() {
		int[] order = { 0, 1, 2, 3 };
		//a separate generator, so it doesn't disturb anything else; same seed -> same rooms
		Random.pushGenerator( Dungeon.seedCurDepth() + 5 );
			Random.shuffle( order );
		Random.popGenerator();
		roomStructure = order;

		for (int room = 0; room < 4; room++) {
			String[] rows = STRUCTURES[order[room]];
			boolean flipX = (room == 1 || room == 3);
			boolean flipY = (room == 2 || room == 3);

			for (int y = 0; y < ROOM_H; y++) {
				for (int x = 0; x < ROOM_W; x++) {
					int sx = flipX ? ROOM_W - 1 - x : x;
					int sy = flipY ? ROOM_H - 1 - y : y;
					if (rows[sy].charAt( sx ) != '#') continue;
					map[(ROOMS[room][0] + x) + (ROOMS[room][1] + y) * W] = Terrain.STATUE;
				}
			}
		}
	}

	//one paralytic dart in every room, on a statue (a desk) the hero can stand next to
	@Override
	protected void createItems() {
		Random.pushGenerator( Dungeon.seedCurDepth() + 6 );
		for (int room = 0; room < 4; room++) {
			ArrayList<Integer> desks = new ArrayList<>();
			for (int y = 0; y < ROOM_H; y++) {
				for (int x = 0; x < ROOM_W; x++) {
					int c = (ROOMS[room][0] + x) + (ROOMS[room][1] + y) * W;
					if (map[c] != Terrain.STATUE) continue;
					//only statues with a free floor cell next to them (diagonals count)
					for (int n : PathFinder.NEIGHBOURS8) {
						if (map[c + n] == Terrain.EMPTY) {
							desks.add( c );
							break;
						}
					}
				}
			}
			if (!desks.isEmpty()) {
				drop( new ParalyticDart().quantity( 1 ), Random.element( desks ) );
			}
		}
		Random.popGenerator();
	}

	//the whole lab counts as the boss room
	@Override
	public boolean inArena( int cell ) {
		return true;
	}

	//the rat waits in the left room, right in front of the purple door
	@Override
	protected void createMobs() {
		LabRat rat = new LabRat();
		rat.pos = RAT_START;
		mobs.add( rat );
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_CAVES;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_CAVES;
	}
}
