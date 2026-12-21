package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FixedDamage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FixedDefense;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Knight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LabRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Sword;
import com.shatteredpixel.shatteredpixeldungeon.levels.BossShuffle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * boss pd: the "controller" (black seal), the one test item ("test" seed only, instead of the
 * separate test items there were before). Using it opens two buttons:
 *  - Stats: fix the damage of the hero's melee hits / fix the hero's defense
 *  - Map:   summon a boss / go to another floor / mapping (light up the floor, like a Scroll of
 *           Magic Mapping)
 * Nothing here spends a turn.
 */
public class RemoteControl extends Item {

	public static final String AC_USE = "USE";

	//the last typed values (they are shown again the next time)
	private static int lastDamage = 25;
	private static int lastDefense = 5;

	{
		image = ItemSpriteSheet.SEAL_BLACK;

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
			GameScene.show( new WndOptions( Messages.get( this, "title" ), Messages.get( this, "body" ),
					Messages.get( this, "stats" ), Messages.get( this, "map" ) ) {
				@Override
				protected void onSelect( int index ) {
					if (index == 0) showStats( hero );
					else if (index == 1) showMap( hero );
				}
			} );
		}
	}

	//---- Stats ----

	private void showStats( final Hero hero ) {
		GameScene.show( new WndOptions( Messages.get( this, "stats" ), Messages.get( this, "stats_body" ),
				Messages.get( this, "damage" ), Messages.get( this, "defense" ) ) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) askDamage( hero );
				else if (index == 1) askDefense( hero );
			}
		} );
	}

	//Fixes the damage of the hero's melee hits (after defense) to the typed value, for every hit,
	// until it is changed again (a negative number or empty text does nothing).
	private void askDamage( final Hero hero ) {
		GameScene.show( new WndTextInput(
				Messages.get( this, "damage" ),
				Messages.get( this, "damage_body" ),
				Integer.toString( lastDamage ),
				4,
				false,
				Messages.get( this, "confirm" ),
				Messages.get( this, "cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				int v = parse( positive, text );
				if (v < 0) return;
				lastDamage = v;
				Buff.affect( hero, FixedDamage.class ).value = v;
				GLog.p( Messages.get( RemoteControl.class, "damage_set", v ) );
			}
		} );
	}

	//Fixes the hero's defense to the typed value until it is changed again.
	private void askDefense( final Hero hero ) {
		GameScene.show( new WndTextInput(
				Messages.get( this, "defense" ),
				Messages.get( this, "defense_body" ),
				Integer.toString( lastDefense ),
				4,
				false,
				Messages.get( this, "confirm" ),
				Messages.get( this, "cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				int v = parse( positive, text );
				if (v < 0) return;
				lastDefense = v;
				Buff.affect( hero, FixedDefense.class ).value = v;
				GLog.p( Messages.get( RemoteControl.class, "defense_set", v ) );
			}
		} );
	}

	//-1 if cancelled or not a number
	private static int parse( boolean positive, String text ) {
		if (!positive) return -1;
		try {
			return Integer.parseInt( text.trim() );
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	//---- Map ----

	private void showMap( final Hero hero ) {
		GameScene.show( new WndOptions( Messages.get( this, "map" ), Messages.get( this, "map_body" ),
				Messages.get( this, "summon" ), Messages.get( this, "warp" ), Messages.get( this, "mapping" ) ) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) showSummon();
				else if (index == 1) showWarp();
				else if (index == 2) mapFloor( hero );
			}
		} );
	}

	//Lights up the whole floor, the same as reading a Scroll of Magic Mapping (secret doors and
	// traps included), without using up anything.
	private void mapFloor( Hero hero ) {
		Level level = Dungeon.level;
		boolean noticed = false;

		for (int i = 0; i < level.length(); i++) {
			if (!level.discoverable[i]) continue;

			level.mapped[i] = true;
			int terr = level.map[i];
			if ((Terrain.flags[terr] & Terrain.SECRET) != 0) {
				level.discover( i );

				if (level.heroFOV[i]) {
					GameScene.discoverTile( i, terr );
					ScrollOfMagicMapping.discover( i );
					noticed = true;
				}
			}
		}
		GameScene.updateFog();

		GLog.i( Messages.get( ScrollOfMagicMapping.class, "layout" ) );
		if (noticed) {
			Sample.INSTANCE.play( Assets.Sounds.SECRET );
		}

		SpellSprite.show( hero, SpellSprite.MAP );
		Sample.INSTANCE.play( Assets.Sounds.READ );
	}

	private static final int MIN_DISTANCE = 4;

	//boss slots (temporary: 6). null = empty slot, shown as "---"
	private static final int SLOTS = 6;

	private static String slotName( int slot ) {
		switch (slot) {
			case 0:  return Messages.get( Knight.class, "name" );
			case 1:  return Messages.get( Sword.class, "name" );
			case 2:  return Messages.get( LabRat.class, "name" );
			default: return "---";
		}
	}

	private static Mob slotBoss( int slot ) {
		switch (slot) {
			case 0:  return new Knight();
			case 1:  return new Sword();
			case 2:  return new LabRat();
			default: return null;
		}
	}

	//Summons the chosen boss (even if one is already alive), so it can be fought again.
	private void showSummon() {
		String[] names = new String[SLOTS];
		for (int i = 0; i < SLOTS; i++) names[i] = slotName( i );

		GameScene.show( new WndOptions( Messages.get( this, "summon" ), Messages.get( this, "summon_body" ), names ) {
			@Override
			protected void onSelect( int index ) {
				summon( index );
			}
		} );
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
		//the Lab Rat has no opening scene here: it starts running at once, with its health bar
		if (boss instanceof LabRat) {
			((LabRat)boss).skipIntro();
			BossHealthBar.assignBoss( boss );
		}
		GLog.p( Messages.get( this, "summoned" ) );
	}

	//The list is made of the sets (1..BOSS_COUNT). Moves the hero at once to the clear floor
	// of the chosen set (to its way in).
	private void showWarp() {
		String[] names = new String[BossShuffle.BOSS_COUNT];
		for (int i = 0; i < names.length; i++) {
			int setNumber = i + 1;
			names[i] = Messages.get( this, "set", setNumber );
			if (setNumber == BossShuffle.setOf( Dungeon.depth )) names[i] += " " + Messages.get( this, "here" );
		}

		GameScene.show( new WndOptions( Messages.get( this, "warp" ), Messages.get( this, "warp_body" ), names ) {
			@Override
			protected void onSelect( int index ) {
				warp( BossShuffle.depthOf( index + 1, BossShuffle.ROLE_CLEAR ) );
			}
		} );
	}

	private void warp( int depth ) {
		//no leaving the floor in the middle of a boss cutscene
		if (Cutscene.isActive()) {
			GLog.w( Messages.get( this, "cutscene" ) );
			return;
		}
		if (depth == Dungeon.depth && Dungeon.branch == 0) {
			GLog.w( Messages.get( this, "same" ) );
			return;
		}

		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = 0;
		//-1: arrive at the floor's way in
		InterlevelScene.returnPos = -1;
		Game.switchScene( InterlevelScene.class );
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
