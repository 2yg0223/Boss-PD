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
		zap = idle.clone();

		//attack and die must NOT loop: when they end, the game is told the attack is over.
		// A short one, so it can attack twice per turn.
		attack = new Animation( 20, false );
		attack.frames( ItemSpriteSheet.film, ItemSpriteSheet.SCIMITAR, ItemSpriteSheet.SCIMITAR );

		die = new Animation( 20, false );
		die.frames( ItemSpriteSheet.film, ItemSpriteSheet.SCIMITAR );

		play( idle );
	}

	//Floats up and down like the Red Sentry (SentrySprite), at twice its speed.
	// The Sentry never moves, so it can write the bobbing straight into y. This sword walks, and
	// the walking writes y too, so here the bobbing is only added while drawing and then taken
	// off again: y itself is never changed by it.
	@Override
	public void draw() {
		if (paused) {
			super.draw();
			return;
		}

		float t = Game.timeTotal * 2f;
		//no floating up and down in the finale
		float bob = finale ? 0f : (float)Math.sin( t );

		float realY = y;
		float realX = x;
		y = realY + bob;
		float lift = 0f;
		if (trembling) {
			//lifted half a cell (8 of 16 pixels) up
			lift = 8f;
			y -= lift;
			//shaking hard: jumps a bit to the sides and up and down, every frame
			x = realX + com.watabou.utils.Random.Float( -1.2f, 1.2f );
			y += com.watabou.utils.Random.Float( -0.8f, 0.8f );
		}
		//the shadow stays on the ground (the same formula as the Sentry)
		shadowOffset = 0.25f - 0.8f * bob + lift;

		super.draw();

		y = realY;
		x = realX;
	}

	//shaking (the finale, before the last hit)
	public boolean trembling = false;

	//the finale: no floating up and down
	public boolean finale = false;
}
