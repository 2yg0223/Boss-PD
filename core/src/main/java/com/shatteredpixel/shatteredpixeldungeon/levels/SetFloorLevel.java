package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

/**
 * Plain placeholder room for the clear and reward floors of a set: a rectangle of floor with
 * the way in (stairs up) in the wall below it and the way down in the wall above it. No mobs, no items.
 *
 * (Levels are re-created by class name when a game is loaded, so they need a
 * no-argument constructor. That's why ClearLevel and RewardLevel are separate small subclasses.)
 */
public abstract class SetFloorLevel extends Level {

	{
		color1 = 0x534f3e;
		color2 = 0xb9d661;
	}

	//size of the floor area, without walls
	protected abstract int roomWidth();
	protected abstract int roomHeight();

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_CAVES;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_HALLS;
	}

	@Override
	protected boolean build() {
		int w = roomWidth();
		int h = roomHeight();

		//floor at x 1..w, y 2..h+1; the stairs sit in the wall rows right above and below it
		setSize( w + 2, h + 4 );
		Painter.fill( this, 0, 0, w + 2, h + 4, Terrain.WALL );
		paintFloor( w, h );

		int cx = (w + 2) / 2;

		int entrance = cx + (h + 2) * width();
		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		map[entrance] = Terrain.ENTRANCE;

		int exit = cx + 1 * width();
		transitions.add( new LevelTransition( this, exit, LevelTransition.Type.REGULAR_EXIT ) );
		map[exit] = Terrain.EXIT;

		return true;
	}

	//paints the floor of the room (the map is all wall at this point). It must keep the cells
	// right above the middle of the first floor row (x = (w + 2) / 2, y = 2) and right below the
	// middle of the last one (y = h + 1) as floor, because the stairs are in the wall next to them.
	// The default is a plain rectangle; a floor can override this to give the room another shape.
	protected void paintFloor( int w, int h ) {
		Painter.fill( this, 1, 2, w, h, Terrain.EMPTY );
	}

	@Override
	public Mob createMob() {
		return null;
	}

	@Override
	protected void createMobs() {
	}

	public Actor addRespawner() {
		return null;
	}

	@Override
	protected void createItems() {
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		return entrance() - width();
	}
}
