package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FixedDefense;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;

import java.util.ArrayList;

//boss pd: TEMPORARY test item (yellow seal, "test" seed only). Fixes the hero's defense to a typed value
//until it is changed again (typing a negative number or empty text does nothing).
public class FixedDefenseSkill extends Item {

	public static final String AC_USE = "USE";

	private static int lastValue = 5;

	{
		image = ItemSpriteSheet.SEAL_YELLOW;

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
	public void execute( final Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			GameScene.show( new WndTextInput(
					Messages.get( this, "title" ),
					Messages.get( this, "body" ),
					Integer.toString( lastValue ),
					4,
					false,
					Messages.get( this, "confirm" ),
					Messages.get( this, "cancel" ) ) {
				@Override
				public void onSelect( boolean positive, String text ) {
					if (!positive) return;
					int v;
					try {
						v = Integer.parseInt( text.trim() );
					} catch (NumberFormatException e) {
						return;
					}
					if (v < 0) return;
					lastValue = v;
					FixedDefense fd = Buff.affect( hero, FixedDefense.class );
					fd.value = v;
					GLog.p( Messages.get( FixedDefenseSkill.class, "set", v ) );
				}
			} );
		}
	}

	//no turn is spent: this is only a test tool

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
