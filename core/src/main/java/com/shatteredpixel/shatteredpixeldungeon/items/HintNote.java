package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

/**
 * Boss hint note: lies on the altar of the clear floor and is taken from next to it.
 * Temporary: the text is only the name of the next boss.
 */
public class HintNote extends Item {

	private static final String BOSS_NAME = "boss_name";

	{
		image = ItemSpriteSheet.HINT_NOTE;

		stackable = false;
		unique = true;
		bones = false;
	}

	//the text of the hint (the name of the boss it is about)
	public String bossName = "";

	public HintNote() {
	}

	public HintNote( String bossName ) {
		this.bossName = bossName;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", bossName );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BOSS_NAME, bossName );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bossName = bundle.getString( BOSS_NAME );
	}
}
