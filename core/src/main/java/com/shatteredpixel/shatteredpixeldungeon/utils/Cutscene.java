package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * Helpers for the boss cutscenes (every boss cutscene should call these at its start).
 */
public class Cutscene {

	//A char that was walking when the cutscene began would keep the walking animation going
	// all through it (the sprite only goes back to idle when the char gets its next turn, which
	// is after the cutscene). This puts it in the standing pose at once.
	public static void freeze( Char ch ) {
		if (ch != null && ch.sprite != null) {
			ch.sprite.idle();
		}
	}

	//the hero, for the cutscene that starts when the hero walked into a trigger
	public static void freezeHero() {
		freeze( Dungeon.hero );
	}
}
