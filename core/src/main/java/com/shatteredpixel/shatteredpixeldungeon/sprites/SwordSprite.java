package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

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

		//turns around the end of its handle (the bottom left corner of the picture), for the
		// swing. The picture may leave its cell while it swings.
		origin.set( HANDLE_X, height - HANDLE_Y );
	}

	//the end of the handle, counted in pixels from the picture's left and bottom edges
	private static final float HANDLE_X = 2f;
	private static final float HANDLE_Y = 2f;

	//---- Swing ----
	//An attack swings the sword through 120 degrees: 60 on each side of the line to the target.
	// The attacks take turns: the 1st starts from the sword's left and ends on its right, the
	// 2nd goes back the other way, and so on. The swing takes as long as the attack itself,
	// 0.2 seconds per turn of attack delay, so a faster sword swings faster.
	private static final float SWING_SPAN = 120f;
	//the direction the blade points in the picture (degrees, 0 = right, clockwise on the screen):
	// the scimitar's tip points up and to the right
	private static final float BLADE_REST_ANGLE = -45f;
	private static final float SWING_SECONDS_PER_TURN = 0.2f;

	private boolean swinging = false;
	private float swingTime, swingDuration, aimAngle;
	private boolean nextFromLeft = true;
	private boolean fromLeft = true;

	//it never flips left and right: the swing turns it toward the target instead
	@Override
	public void turnTo( int from, int to ) {
	}

	@Override
	public synchronized void attack( int cell, Callback callback ) {
		if (ch != null) {
			int w = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.width();
			double dx = cell % w - ch.pos % w;
			double dy = cell / w - ch.pos / w;
			aimAngle = (float)Math.toDegrees( Math.atan2( dy, dx ) );

			float delay = ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
					? ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)ch).attackDelay() : 1f;
			swingDuration = Math.max( 0.05f, delay * SWING_SECONDS_PER_TURN );
			//the attack animation (2 frames) lasts as long as the swing
			attack.delay = swingDuration / 2f;

			fromLeft = nextFromLeft;
			nextFromLeft = !nextFromLeft;
			swingTime = 0f;
			swinging = true;
		}
		super.attack( cell, callback );
	}

	@Override
	public void update() {
		super.update();
		if (swinging) {
			swingTime += Game.elapsed;
			float p = Math.min( 1f, swingTime / swingDuration );
			float half = SWING_SPAN / 2f;
			//seen from the sword toward the target, its left is the counter-clockwise side
			float offset = fromLeft ? -half + SWING_SPAN * p : half - SWING_SPAN * p;
			angle = aimAngle - BLADE_REST_ANGLE + offset;
		} else if (!dead && ch != null) {
			//the blade always points at the hero (a picture that isn't in the game, like the one
			// in the info window, stays as it is)
			angle = facingAngle();
		}
	}

	private boolean dead = false;

	//the angle that makes the blade point at the hero (0 = the picture as it is)
	private float facingAngle() {
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (ch == null || hero == null || hero.sprite == null) return 0f;
		double dx = hero.sprite.x + hero.sprite.width / 2 - (x + width / 2);
		double dy = hero.sprite.y + hero.sprite.height / 2 - (y + height / 2);
		if (dx == 0 && dy == 0) return angle;
		return (float)Math.toDegrees( Math.atan2( dy, dx ) ) - BLADE_REST_ANGLE;
	}

	private void endSwing() {
		swinging = false;
		angle = dead ? 0f : facingAngle();
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		if (anim == attack) endSwing();
		super.onComplete( anim );
	}

	@Override
	public void die() {
		dead = true;
		endSwing();
		super.die();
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
