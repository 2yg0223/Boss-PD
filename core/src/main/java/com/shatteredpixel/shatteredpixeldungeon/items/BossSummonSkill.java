package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Knight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Sword;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Random;

import java.util.ArrayList;

//boss pd: TEMPORARY test item (purple seal, "test" seed only). Opens a list of boss slots and summons the chosen boss
//(even if one is already alive), so it can be fought again.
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

	//boss slots (temporary: 6). null = empty slot, shown as "---"
	private static final int SLOTS = 6;

	private static String slotName( int slot ) {
		switch (slot) {
			case 0:  return Messages.get( Knight.class, "name" );
			case 1:  return Messages.get( Sword.class, "name" );
			default: return "---";
		}
	}

	private static Mob slotBoss( int slot ) {
		switch (slot) {
			case 0:  return new Knight();
			case 1:  return new Sword();
			default: return null;
		}
	}

	@Override
	public void execute( final Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			String[] names = new String[SLOTS];
			for (int i = 0; i < SLOTS; i++) names[i] = slotName( i );

			GameScene.show( new WndOptions( Messages.get( this, "title" ), Messages.get( this, "body" ), names ) {
				@Override
				protected void onSelect( int index ) {
					summon( index );
				}
			} );
		}
	}

	private void summon( int slot ) {
		Mob boss = slotBoss( slot );
		if (boss == null) {
			GLog.w( Messages.get( this, "none" ) );
			return;
		}

		Level level = Dungeon.level;
		Hero hero = Dungeon.hero;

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
		//the Sword is already awake and hunting: show its health bar right away
		if (boss instanceof Sword) {
			BossHealthBar.assignBoss( boss );
		}
		GLog.p( Messages.get( this, "summoned" ) );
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
