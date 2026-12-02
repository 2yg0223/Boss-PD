package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cube;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

/**
 * The Cube's floor. NOT USED in the game for now (boss2 is the plain arena again); kept so it can
 * be brought back: make Boss2Level (or another floor) extend this or copy it. Prison look.
 *
 * A 15x15 square room. The Cube sits in a 3x3 hollow dug into the middle of the top wall: its
 * bottom row is the first row of the wall (right next to the floor), the other two rows are
 * behind it, deeper in the wall. Only the position is like that, nothing is drawn differently.
 *
 *   y 0-1  wall
 *   y 2-4  the hollow (3 wide), the Cube's rows 1-3
 *   y 5-19 the floor (15 rows)
 */
public class CubeBossLevel extends BossArenaLevel {

	{
		color1 = 0x6a723d;
		color2 = 0x88924c;
	}

	//the floor is a 15x15 square (odd, so the Cube can be exactly in the middle)
	private static final int ROOM = 15;
	//wall around it: more on top, to have room for the Cube's hollow
	private static final int MARGIN_SIDE = 2;
	private static final int MARGIN_TOP = 5;
	private static final int MARGIN_BOTTOM = 2;

	private static final int W = ROOM + 2 * MARGIN_SIDE;
	private static final int H = ROOM + MARGIN_TOP + MARGIN_BOTTOM;

	private static final int FLOOR_LEFT = MARGIN_SIDE;
	private static final int FLOOR_TOP = MARGIN_TOP;
	private static final int FLOOR_BOTTOM = MARGIN_TOP + ROOM - 1;

	//the middle column of the Cube: exactly the middle of the floor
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

		//the way in is at the bottom middle of the room, the way down is where the Cube stands
		int entrance = CUBE_X + (FLOOR_BOTTOM - 1) * W;
		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		map[entrance] = Terrain.ENTRANCE;

		int exit = CUBE_X + CUBE_Y * W;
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
