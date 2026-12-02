package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SwordImage;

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

	//the image of the sword stands on the altar; touching it turns it into the boss
	@Override
	protected void createMobs() {
		SwordImage image = new SwordImage();
		image.pos = arenaCenterCell();
		mobs.add( image );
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
