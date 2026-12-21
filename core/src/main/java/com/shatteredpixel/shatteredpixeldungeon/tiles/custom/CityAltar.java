package com.shatteredpixel.shatteredpixeldungeon.tiles.custom;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.Tilemap;

//boss pd: the pedestal of the dwarven city (its region deco tile), drawn on any floor.
// Used as the altar of the clear floor.
public class CityAltar extends CustomTilemap {

	{
		texture = Assets.Environment.TILES_CITY;
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( new int[]{ DungeonTileSheet.FLAT_REGION_DECO }, 1 );
		return v;
	}
}
