package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LabRat;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;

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
 * Every door is locked.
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
		"#####..#.....#...#..#..#######",
		"#####..#.....#...#..#..#######",
		"#####..#.....#...#..#..#######",
		"######D#######...####D########",
		"#####.....................####",
		"#####.....................####",
		"########D#####MMM########D####",
		"########..#..#...#.....#..####",
		"########..#..#...#.....#..####",
		"########..#..#...#.....#..####",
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

		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		transitions.add( new LevelTransition( this, exit, LevelTransition.Type.REGULAR_EXIT ) );

		return true;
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
