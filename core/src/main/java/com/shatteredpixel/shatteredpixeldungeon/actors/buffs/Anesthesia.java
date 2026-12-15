package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * boss pd: the paralysis of the anesthetic round (the paralytic dart). It is a paralysis (the target
 * can't do anything) that damage can't break, and the one the Lab Rat doesn't regenerate in.
 */
public class Anesthesia extends Paralysis {

	public static final float DURATION = 8f;

	//damage doesn't break it
	@Override
	public void processDamage( int damage ) {
	}

	//when it is over, the aftereffect begins
	@Override
	public void detach() {
		Char ch = target;
		super.detach();
		if (ch != null && ch.isAlive()) {
			Buff.prolong( ch, Aftereffect.class, Aftereffect.DURATION );
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ANESTHESIA;
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, (DURATION - visualcooldown()) / DURATION );
	}
}
