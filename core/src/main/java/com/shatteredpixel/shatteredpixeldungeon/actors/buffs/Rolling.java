package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * Boss PD: set on the hero when it rolls. While it is on, every attack against the hero
 * misses (see Char.hit). The hero removes it at the start of its next turn, so it covers
 * exactly the mob actions that happen after the roll.
 */
public class Rolling extends Buff {

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}
}
