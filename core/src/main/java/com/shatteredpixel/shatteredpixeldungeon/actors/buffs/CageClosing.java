package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.ClearLevel;
import com.watabou.utils.Bundle;

//boss pd: counts the 2 turns between the cage trap and the closing of the passage (hidden buff)
public class CageClosing extends Buff {

	private static final String TURNS = "turns";

	private int turns = 2;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean attachTo( com.shatteredpixel.shatteredpixeldungeon.actors.Char target ) {
		if (super.attachTo( target )) {
			//first count one turn after the trap was stepped on
			postpone( TICK );
			return true;
		}
		return false;
	}

	@Override
	public boolean act() {
		turns--;
		if (turns <= 0) {
			if (Dungeon.level instanceof ClearLevel) {
				((ClearLevel) Dungeon.level).closeCage();
			}
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
