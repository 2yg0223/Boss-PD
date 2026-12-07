package com.shatteredpixel.shatteredpixeldungeon.sprites;

/**
 * The Lab Rat: an albino rat (the vanilla albino rat picture, for now).
 * The run/idle helpers are for the opening scene, where the sprite is moved by hand.
 */
public class LabRatSprite extends AlbinoSprite {

	public void playRun() {
		play( run );
	}

	public void playIdle() {
		play( idle );
	}
}
