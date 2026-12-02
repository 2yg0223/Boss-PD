package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordSprite;

/**
 * The Sword: boss of the boss2 floor.
 * PLACEHOLDER for now: it only stands on the altar in the middle of the room, upside down,
 * and does nothing. It can't be hurt yet. Name and description are in the messages files.
 */
public class Sword extends Mob {

	{
		spriteClass = SwordSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 0;

		//stands still, doesn't act
		state = PASSIVE;

		properties.add(Property.INORGANIC);
		properties.add(Property.IMMOVABLE);
	}

	//can't be hurt until the fight is made
	@Override
	public boolean isInvulnerable( Class effect ) {
		return true;
	}
}
