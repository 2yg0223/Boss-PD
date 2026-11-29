package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * Boss PD: set on the hero when it parries. The first attack against the hero is blocked
 * (see Char.attack) and this buff is used up. The hero removes it at the start of its next
 * turn, so it only covers the mob actions that happen right after the parry.
 */
public class Parrying extends Buff {

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}
}
