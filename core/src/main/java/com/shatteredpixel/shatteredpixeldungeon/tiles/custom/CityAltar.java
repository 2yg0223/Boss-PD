package com.shatteredpixel.shatteredpixeldungeon.tiles.custom;

import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;

//boss pd: the pedestal of the dwarven city (its region deco tile with the blue floor made see-through,
// bosspd/altar.png), drawn on top of any floor.
// Used as the altar of the clear floor.
public class CityAltar extends CustomTilemap {

	{
		texture = "bosspd/altar.png";
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( new int[]{ 0 }, 1 );
		return v;
	}
}
