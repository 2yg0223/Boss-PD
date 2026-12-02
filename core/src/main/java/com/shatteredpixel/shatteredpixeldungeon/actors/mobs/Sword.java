package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;

/**
 * The Sword: boss of the boss2 floor. It is made when the hero touches the SwordImage on the
 * altar. PLACEHOLDER for now: the stats below are temporary and it doesn't act yet. Name and
 * description (temporary) are in the messages files.
 */
public class Sword extends Mob {

	{
		spriteClass = SwordSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 5;

		//doesn't act yet
		state = PASSIVE;

		properties.add(Property.BOSS);
		properties.add(Property.INORGANIC);
	}

	//after loading a game the boss health bar needs to be set again
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}
}
