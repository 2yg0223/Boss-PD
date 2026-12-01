package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.utils.PointF;

/**
 * Cube boss sprite. TEMPORARY: one image, used as it is at its own size (no animation, the
 * empty margin is cropped off the file). It is centred on the middle cell of the 3x3 body.
 */
public class CubeSprite extends MobSprite {

	public CubeSprite() {
		super();

		texture( Assets.Sprites.CUBE );

		//the whole image is one frame (whatever its size)
		TextureFilm frames = new TextureFilm( texture, texture.width, texture.height );

		idle = new MovieClip.Animation( 1, true );
		idle.frames( frames, 0 );

		run = idle.clone();

		die = new MovieClip.Animation( 1, false );
		die.frames( frames, 0 );

		attack = idle.clone();
		zap = idle.clone();

		play( idle );
	}

	//the sprite is placed by the centre cell of the body (the char's pos)
	@Override
	public PointF worldToCamera( int cell ) {
		final int csize = DungeonTilemap.SIZE;
		int w = Dungeon.level.width();
		//the image is centred on the middle cell, so it sits in the middle of the 3x3 body
		return new PointF(
				PixelScene.align( Camera.main, ((cell % w) + 0.5f) * csize - width() * 0.5f ),
				PixelScene.align( Camera.main, ((cell / w) + 0.5f) * csize - height() * 0.5f )
		);
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//no shadow under the big square
		renderShadow = false;
	}

	//TEMPORARY numbers of the charge, in cells per second: it starts slow, speeds up steadily and
	// stops speeding up at the top speed, which it keeps until the wall. (The top speed is the one
	// it always had: 0.04 s per cell.)
	private static final float DASH_START_SPEED = 4f;
	private static final float DASH_TOP_SPEED = 25f;
	private static final float DASH_ACCELERATION = 60f;

	//the charge: flies to the new centre cell, 'cells' cells away (the actors wait until it ends)
	public void dash( int to, final int cells ) {
		if (parent == null || cells <= 0) {
			place( to );
			return;
		}

		final float v0 = DASH_START_SPEED, vMax = DASH_TOP_SPEED, a = DASH_ACCELERATION;
		//the time and the distance of the speeding up part
		final float accTime = (vMax - v0) / a;
		final float accDist = v0 * accTime + a * accTime * accTime / 2f;
		//total time: either it is still speeding up at the wall, or it has a part at top speed
		final float total = cells <= accDist
				? ((float)Math.sqrt( v0 * v0 + 2f * a * cells ) - v0) / a
				: accTime + (cells - accDist) / vMax;

		motion = new PosTweener( this, worldToCamera( to ), total ) {
			@Override
			protected void updateValues( float progress ) {
				float t = progress * total;
				float dist = t <= accTime
						? v0 * t + a * t * t / 2f
						: accDist + vMax * (t - accTime);
				super.updateValues( Math.max( 0f, Math.min( 1f, dist / cells ) ) );
			}
		};
		motion.listener = this;
		parent.add( motion );
		isMoving = true;
	}

	//never flipped: the image is used as it is
	@Override
	public void turnTo( int from, int to ) {
	}
}
