package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Sword;

/**
 * boss2 floor: the Sword's room. Prison look. It is the same round (elliptical) room as the
 * Knight's, with an altar in the middle; the Sword stands upside down on it.
 */
public class Boss2Level extends BossArenaLevel {

	{
		color1 = 0x6a723d;
		color2 = 0x88924c;
	}

	//no corridors above and below the room
	@Override
	protected boolean hasCorridors() {
		return false;
	}

	@Override
	protected boolean build() {
		if (!super.build()) return false;

		//the altar in the middle of the room
		map[arenaCenterCell()] = Terrain.PEDESTAL;

		return true;
	}

	//the boss of this floor stands on the altar
	@Override
	protected void createMobs() {
		Sword sword = new Sword();
		sword.pos = arenaCenterCell();
		mobs.add( sword );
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
