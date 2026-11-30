package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Knight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Boss1Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

//boss pd: TEMPORARY test item (purple seal, "test" seed only). Summons the boss of the current floor,
//even if it is still alive, so it can be fought again.
public class BossSummonSkill extends Item {

	public static final String AC_USE = "USE";

	private static final int MIN_DISTANCE = 4;

	{
		image = ItemSpriteSheet.SEAL_PURPLE;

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
			Level level = Dungeon.level;

			Mob boss;
			if (level instanceof Boss1Level) {
				boss = new Knight();
			} else {
				GLog.w( Messages.get( this, "none" ) );
				return;
			}

			int cell = -1;
			for (int i = 0; i < 500; i++) {
				int c = Random.Int( level.length() );
				if (level.passable[c] && !level.solid[c] && !level.avoid[c] && !level.pit[c]
						&& Actor.findChar( c ) == null
						&& level.distance( c, hero.pos ) >= MIN_DISTANCE) {
					cell = c;
					break;
				}
			}
			if (cell == -1) {
				GLog.w( Messages.get( this, "nospace" ) );
				return;
			}

			boss.pos = cell;
			GameScene.add( boss );
			GLog.p( Messages.get( this, "summoned" ) );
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
