package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LabRat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * boss pd: the stun of the Lab Rat itself (wall bump, broken door). The rat counts it in actions
 * (see LabRat), so this buff is only what shows it: the paralysis icon and the paralysed look.
 * The Lab Rat adds it when the stun starts and removes it when the stun is over.
 */
public class RatStun extends Buff {

	{
		type = buffType.NEGATIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.PARALYSIS;
	}

	@Override
	public String toString() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		int left = target instanceof LabRat ? ((LabRat)target).stunActionsLeft() : 0;
		return Messages.get( this, "desc", left );
	}

	@Override
	public void fx( boolean on ) {
		if (on) target.sprite.add( CharSprite.State.PARALYSED );
		else if (target.paralysed <= 0) target.sprite.remove( CharSprite.State.PARALYSED );
	}
}
