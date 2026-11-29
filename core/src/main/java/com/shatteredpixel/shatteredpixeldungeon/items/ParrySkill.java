package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Parrying;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

/**
 * Parry skill item (blue seal).
 * The hero stays in place for 1 turn and blocks the first attack made against it.
 * It only blocks: any extra effect depending on the attack is not done here.
 * No cooldown if it blocked something. If it blocked nothing, the cooldown starts when the
 * parry runs out (see Hero.act), so it can't just be spammed.
 */
public class ParrySkill extends Item {

	public static final String AC_USE = "USE";

	//temporary value, only used when the parry blocked nothing: shows 5, 4, 3, 2, 1 then 0 = ready
	public static final float COOLDOWN = 5f;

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
			//0 left means the cooldown is over
			ParryCooldown cd = hero.buff( ParryCooldown.class );
			if (cd != null && cd.cooldown() > 0) {
				GLog.w( Messages.get( this, "cooldown", (int)Math.ceil( cd.cooldown() ) ) );
				return;
			}

			//the first attack against the hero until its next action is blocked
			Buff.affect( hero, Parrying.class );

			Invisibility.dispel();
			hero.spendAndNext( Actor.TICK );
		}
	}

	@Override
	public String status() {
		Hero hero = Dungeon.hero;
		if (hero != null) {
			ParryCooldown cd = hero.buff( ParryCooldown.class );
			//no 0 is shown: 0 means the cooldown is over
			if (cd != null && cd.cooldown() > 0) return Integer.toString( (int)Math.ceil( cd.cooldown() ) );
		}
		return null;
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
