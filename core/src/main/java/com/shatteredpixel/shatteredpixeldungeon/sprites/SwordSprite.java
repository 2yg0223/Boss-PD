package com.shatteredpixel.shatteredpixeldungeon.sprites;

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
}
