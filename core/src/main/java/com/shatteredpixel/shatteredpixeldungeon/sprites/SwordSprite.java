package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.Game;

/**
 * Sword boss sprite (the real Sword, standing right way up). TEMPORARY: it uses the Scimitar
 * item image, not turned.
 */
public class SwordSprite extends MobSprite {

	public SwordSprite() {
		super();

		//the item sheet, not a character sheet
		texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.ITEMS );

		idle = new Animation( 1, true );
		idle.frames( ItemSpriteSheet.film, ItemSpriteSheet.SCIMITAR );

		run = idle.clone();
		attack = idle.clone();
		zap = idle.clone();
		die = idle.clone();

		play( idle );
	}

	//Floats up and down like the Red Sentry (SentrySprite), at twice its speed.
	private float baseY = Float.NaN;

	@Override
	public void place( int cell ) {
		super.place( cell );
		baseY = y;
	}

	@Override
	public void update() {
		super.update();

		if (!paused) {
			if (Float.isNaN( baseY )) baseY = y;
			float t = Game.timeTotal * 2f;
			y = baseY + (float)Math.sin( t );
			shadowOffset = 0.25f - 0.8f * (float)Math.sin( t );
		}
	}
}
