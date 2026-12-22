package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CageClosing;
import com.shatteredpixel.shatteredpixeldungeon.levels.ClearLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;

//boss pd: looks like the gripping trap (iron trap). Stepping on it shakes the screen; 2 turns later
// the passage of the clear floor is closed with prison cages (see ClearLevel.closeCage).
public class CageTrap extends Trap {

	{
		color = GREY;
		shape = DOTS;

		canBeHidden = false;
	}

	@Override
	public void activate() {
		if (!(Dungeon.level instanceof ClearLevel)) return;

		PixelScene.shake( 3, 0.7f );

		//both traps are used up by one step
		((ClearLevel) Dungeon.level).disarmCageTraps();

		Buff.affect( Dungeon.hero, CageClosing.class );
	}
}
