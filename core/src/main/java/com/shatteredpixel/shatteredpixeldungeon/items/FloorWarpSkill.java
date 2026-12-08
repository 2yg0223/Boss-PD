package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.BossShuffle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;

import java.util.ArrayList;

//boss pd: TEMPORARY test item (black seal, "test" seed only). Opens a list of floors and moves the
// hero to the chosen one at once (to its way in). Floors: 0 (start), the boss floors, the dead end.
public class FloorWarpSkill extends Item {

	public static final String AC_USE = "USE";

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

	//0 = start floor, 1..BOSS_COUNT = boss floors, BOSS_COUNT+1 = the dead end after them
	private static int lastFloor() {
		return BossShuffle.BOSS_COUNT + 1;
	}

	@Override
	public void execute( final Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			String[] names = new String[lastFloor() + 1];
			for (int d = 0; d <= lastFloor(); d++) {
				names[d] = Messages.get( this, "floor", d );
				if (d == Dungeon.depth) names[d] += " " + Messages.get( this, "here" );
			}

			GameScene.show( new WndOptions( Messages.get( this, "title" ), Messages.get( this, "body" ), names ) {
				@Override
				protected void onSelect( int index ) {
					warp( index );
				}
			} );
		}
	}

	private void warp( int depth ) {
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
