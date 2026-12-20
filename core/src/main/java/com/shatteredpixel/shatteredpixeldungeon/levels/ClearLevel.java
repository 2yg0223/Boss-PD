package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

/**
 * First floor of a set: the clear room (hint or consumable). 9x9, bullet-shaped (square top, round bottom).
 *
 * Its way up leads back to the boss floor of the previous set (or the start floor). That
 * way stays open until the hero has made the choice here; after that it is closed.
 */
public class ClearLevel extends SetFloorLevel {

	private static final String CHOSEN = "chosen";

	//true once the hero has made the choice of this room, the way back is closed from then on
	private boolean chosen = false;

	@Override
	protected int roomWidth() {
		return 9;
	}

	@Override
	protected int roomHeight() {
		return 9;
	}

	//bullet shape (like a U): a square top and a round bottom. The round part is the lower half of
	// an ellipse, so for the 9x9 room: 4 rows of square on top, then rows 9, 9, 7, 7, 3 wide.
	@Override
	protected void paintFloor( int w, int h ) {
		//rows of the round part; the square part has the rest
		int round = (h + 1) / 2;
		int squareRows = h - round;

		//the whole ellipse (twice as tall as its lower half), placed so that its lower half
		// ends at the last floor row
		Painter.fillEllipse( this, 1, 2 + squareRows - round, w, round * 2, Terrain.EMPTY );

		//the upper half of the ellipse sticks out of the room into the wall rows above it
		Painter.fill( this, 0, 0, width(), 2, Terrain.WALL );

		//the square part
		Painter.fill( this, 1, 2, w, squareRows, Terrain.EMPTY );
	}

	public boolean hasChosen() {
		return chosen;
	}

	//to be called when the choice (hint or consumable) is confirmed
	public void confirmChoice() {
		chosen = true;
	}

	@Override
	public boolean activateTransition( Hero hero, LevelTransition transition ) {
		if (chosen && transition.type == LevelTransition.Type.REGULAR_ENTRANCE) {
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndMessage( Messages.get( hero, "no_return" ) ) );
				}
			} );
			return false;
		}
		return super.activateTransition( hero, transition );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHOSEN, chosen );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chosen = bundle.getBoolean( CHOSEN );
	}
}
