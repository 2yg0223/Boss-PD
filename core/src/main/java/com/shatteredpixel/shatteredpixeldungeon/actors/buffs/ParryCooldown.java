package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * Boss PD: cooldown of the parry skill. The remaining turns are shown on the quickslot.
 */
public class ParryCooldown extends FlavourBuff {

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public void detach() {
		super.detach();
		Item.updateQuickslot();
	}
}
