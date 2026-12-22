package com.shatteredpixel.shatteredpixeldungeon.tiles.custom;

import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;

//boss pd: the prison cage (region deco of the prison floors, gaps made see-through, bosspd/cage.png),
// drawn on top of any floor. Closes the passage of the clear floor.
public class PrisonCage extends CustomTilemap {

	{
		texture = "bosspd/cage.png";
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( new int[]{ 0 }, 1 );
		return v;
	}
}
