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
 * Cube boss sprite. TEMPORARY: one 64x64 image, used as it is (no animation).
 * It covers the 3x3 cells of the body: the image's top-left corner sits on the top-left cell
 * of the body, so the picture lines up with the 9 hitbox cells.
 */
public class CubeSprite extends MobSprite {

	private static final int FRAME_SIZE = 64;

	public CubeSprite() {
		super();

		texture( Assets.Sprites.CUBE );

		TextureFilm frames = new TextureFilm( texture, FRAME_SIZE, FRAME_SIZE );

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
		return new PointF(
				PixelScene.align( Camera.main, ((cell % w) - 1) * csize ),
				PixelScene.align( Camera.main, ((cell / w) - 1) * csize )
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
