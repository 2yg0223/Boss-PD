package com.shatteredpixel.shatteredpixeldungeon.sprites;

/**
 * Sprite of the Sword's image (not the boss). TEMPORARY: it uses the Scimitar item image turned upside down (180
 * degrees), as if it were stuck point-down in the altar.
 */
public class SwordImageSprite extends MobSprite {

	public SwordImageSprite() {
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

		//turn it upside down around its own middle
		origin.set( width / 2, height / 2 );
		angle = 180f;
	}

	//stuck in the altar: no shadow (link() switches it on, so it is switched off again after it)
	@Override
	public void link( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ) {
		super.link( ch );
		renderShadow = false;
	}
}
