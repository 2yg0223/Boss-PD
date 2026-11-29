package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Parrying;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

/**
 * Parry skill item (blue seal).
 * The hero stays in place for 1 turn and blocks the first attack made against it.
 * It only blocks: any extra effect depending on the attack is not done here.
 * No cooldown (some attacks can't be parried, unlike the roll).
 */
public class ParrySkill extends Item {

	public static final String AC_USE = "USE";

	{
		image = ItemSpriteSheet.SEAL_BLUE;

		defaultAction = AC_USE;

		unique = true;
		bones = false;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			//the first attack against the hero until its next action is blocked
			Buff.affect( hero, Parrying.class );

			Invisibility.dispel();
			hero.spendAndNext( Actor.TICK );
		}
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
