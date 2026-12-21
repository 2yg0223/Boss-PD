package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * Helpers for the boss cutscenes (every boss cutscene should call these at its start).
 */
public class Cutscene {

	//true from the start of a cutscene until the hero is ready for input again (see end()).
	// While it is true the hero can't leave the floor (stairs, the remote control's warp) and the
	// busy indicator (the turning hourglass) is hidden.
	private static boolean active = false;

	public static boolean isActive() {
		return active;
	}

	//the cutscene is over: called when the hero gets control back (Hero.ready), and when the
	// level changes
	public static void end() {
		active = false;
	}

	//A char that was walking when the cutscene began would keep the walking animation going
	// all through it (the sprite only goes back to idle when the char gets its next turn, which
	// is after the cutscene). This puts it in the standing pose at once.
	public static void freeze( Char ch ) {
		if (ch != null && ch.sprite != null) {
			ch.sprite.idle();
		}
	}

	//the hero, for the cutscene that starts when the hero walked into a trigger.
	// This is also what marks the start of the cutscene (see isActive)
	public static void freezeHero() {
		active = true;
		freeze( Dungeon.hero );
	}
}
