package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cube;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

/**
 * boss2 floor (the Cube). Prison look.
 *
 * A 20x20 square room. The Cube sits in a 3x3 hollow dug into the middle of the top wall: its
 * bottom row is the first row of the wall (right next to the floor), the other two rows are
 * behind it, deeper in the wall. Only the position is like that, nothing is drawn differently.
 *
 *   y 0-1  wall
 *   y 2-4  the hollow (3 wide), the Cube's rows 1-3
 *   y 5-24 the floor (20 rows)
 */
public class Boss2Level extends BossArenaLevel {

	{
		color1 = 0x6a723d;
		color2 = 0x88924c;
	}

	//the floor is a 20x20 square
	private static final int ROOM = 20;
	//wall around it: more on top, to have room for the Cube's hollow
	private static final int MARGIN_SIDE = 2;
	private static final int MARGIN_TOP = 5;
	private static final int MARGIN_BOTTOM = 2;

	private static final int W = ROOM + 2 * MARGIN_SIDE;
	private static final int H = ROOM + MARGIN_TOP + MARGIN_BOTTOM;

	private static final int FLOOR_LEFT = MARGIN_SIDE;
	private static final int FLOOR_TOP = MARGIN_TOP;
	private static final int FLOOR_BOTTOM = MARGIN_TOP + ROOM - 1;

	//the middle column of the Cube. The floor is 20 wide, so there is no exact middle: this is
	// 1 cell to the right of it
	private static final int CUBE_X = FLOOR_LEFT + ROOM / 2;
	//the Cube's middle row: its bottom row is the wall row right above the floor
	private static final int CUBE_Y = FLOOR_TOP - 2;

	@Override
	protected boolean build() {

		setSize( W, H );

		Painter.fill( this, 0, 0, W, H, Terrain.WALL );
		Painter.fill( this, FLOOR_LEFT, FLOOR_TOP, ROOM, ROOM, Terrain.EMPTY );

		//the hollow for the Cube
		Painter.fill( this, CUBE_X - 1, CUBE_Y - 1, 3, 3, Terrain.EMPTY );

		//the way in is at the bottom middle of the room, the way down in its top left corner
		int entrance = CUBE_X + (FLOOR_BOTTOM - 1) * W;
		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		map[entrance] = Terrain.ENTRANCE;

		int exit = (FLOOR_LEFT + 3) + (FLOOR_TOP + 1) * W;
		transitions.add( new LevelTransition( this, exit, LevelTransition.Type.REGULAR_EXIT ) );
		map[exit] = Terrain.EXIT;

		return true;
	}

	@Override
	protected void createMobs() {
		Cube cube = new Cube();
		cube.pos = CUBE_X + CUBE_Y * W;
		mobs.add( cube );
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_PRISON;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_PRISON;
	}
}
