package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

//boss pd: TEMPORARY test buff. The hero's next melee hit deals exactly this much damage (after defense).
public class FixedDamage extends Buff {

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	public int value = 10;

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	private static final String VALUE = "value";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VALUE, value );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		value = bundle.getInt( VALUE );
	}
}
