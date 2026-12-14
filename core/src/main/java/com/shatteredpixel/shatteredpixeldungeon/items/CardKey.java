package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * boss pd: the card key the Lab Rat drops when it dies. It has no use yet, and the picture is the
 * "???'s record" page for now.
 */
public class CardKey extends Item {

	{
		image = ItemSpriteSheet.HALLS_PAGE;

		unique = true;
		bones = false;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
