package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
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

	//never flipped: the image is used as it is
	@Override
	public void turnTo( int from, int to ) {
	}
}
