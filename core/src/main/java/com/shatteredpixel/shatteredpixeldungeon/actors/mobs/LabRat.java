package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Boss3Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LabRatSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;

/**
 * The Lab Rat (boss3). For now only its opening scene is made: it stays still (no attacks yet).
 *
 * Opening scene (real time, nothing else acts until it ends), when the hero crosses the mint line:
 *  - the camera glides to the middle between the purple and the pink door
 *  - the screen shakes 3 times; on the 3rd the rat breaks the purple door and stops in front of it
 *  - 2 seconds of nothing
 *  - it rams the pink door 3 times: the 1st straight from where it stands, the 2nd and 3rd backing
 *    off slowly then rushing forward; every ram shakes the screen, the 3rd breaks the pink door
 *  - the camera glides back to the hero
 */
public class LabRat extends Mob {

	{
		spriteClass = LabRatSprite.class;

		//temporary values (the fight isn't made yet)
		HP = HT = 100;
		EXP = 0;
		defenseSkill = 0;

		state = PASSIVE;

		properties.add( Property.BOSS );
	}

	private boolean introDone = false;

	@Override
	protected boolean act() {
		if (!introDone && heroCrossedLine()) {
			introDone = true;
			Dungeon.hero.interrupt();
			runIntro();
			//the scene ends the turn itself with next()
			return false;
		}
		return super.act();
	}

	private boolean heroCrossedLine() {
		if (!(Dungeon.level instanceof Boss3Level) || Dungeon.hero == null) return false;
		return Dungeon.hero.pos / Dungeon.level.width() < Boss3Level.MINT_ROW;
	}

	//no attacks for now: it never notices the hero
	@Override
	public void beckon( int cell ) {
	}

	//---- the opening scene ----

	//small shake used for every hit
	private static final float SHAKE_MAG = 2.5f;
	private static final float SHAKE_TIME = 0.4f;

	//camera glide time (each way)
	private static final float CAM_TIME = 1.2f;
	//pause before the first shake, and between the shakes
	private static final float SHAKE_GAP = 0.8f;
	//the rat bursts through the purple door this fast
	private static final float BURST_TIME = 0.15f;
	//the pause before the rams
	private static final float WAIT_TIME = 2f;
	//backing off (slow) and rushing in (fast)
	private static final float BACK_TIME = 0.9f;
	private static final float RUSH_TIME = 0.12f;
	//how far into the door the rat's head goes when it hits (in tiles), and the bounce back
	private static final float HIT_DEPTH = 0.35f;
	private static final float BOUNCE_TIME = 0.15f;

	private static final int W = Boss3Level.W;
	//in front of the purple door (the corridor side), and in front of the pink door
	private static final int PURPLE_FRONT = Boss3Level.PURPLE_DOOR + 1;
	private static final int PINK_FRONT = Boss3Level.PINK_DOOR - 1;
	//the middle between the two doors
	private static final int MIDDLE = (Boss3Level.PURPLE_DOOR + Boss3Level.PINK_DOOR) / 2;

	//the part of the lab the scene happens in: the two rooms and the corridor between them
	private static final int REVEAL_L = 4, REVEAL_T = 10, REVEAL_W = 23, REVEAL_H = 7;

	//The rat starts behind a locked door, out of the hero's sight, so by default neither it nor the
	// rooms would be drawn (sprites follow the hero's field of view, the rest is under fog).
	// For the scene everything in that part of the lab counts as seen.
	private void revealScene() {
		Level level = Dungeon.level;
		for (int y = REVEAL_T; y < REVEAL_T + REVEAL_H; y++) {
			for (int x = REVEAL_L; x < REVEAL_L + REVEAL_W; x++) {
				int c = x + y * level.width();
				level.heroFOV[c] = true;
				level.visited[c] = true;
			}
		}
		if (sprite != null) {
			sprite.visibleOutOfFFOV = true;
			sprite.visible = true;
		}
		GameScene.updateFog( REVEAL_L, REVEAL_T, REVEAL_W, REVEAL_H );
	}

	private void runIntro() {
		revealScene();
		final PointF heroView = heroCenter();
		final PointF middle = DungeonTilemap.tileCenterToWorld( MIDDLE );

		glideCamera( heroView, middle, CAM_TIME, () ->
		later( SHAKE_GAP, () -> {
			shake();
			later( SHAKE_GAP, () -> {
				shake();
				later( SHAKE_GAP, () -> {
					shake();
					burstThroughPurple( () ->
					later( WAIT_TIME, () ->
					ram( false, () ->
					later( 0.5f, () ->
					ram( true, () ->
					later( 0.5f, () ->
					ram( true, () -> {
						breakDoor( Boss3Level.PINK_DOOR );
						later( 0.8f, () ->
						glideCamera( middle, heroCenter(), CAM_TIME, this::endIntro ) );
					} ) ) ) ) ) ) );
				} );
			} );
		} ) );
	}

	private void endIntro() {
		if (sprite != null) sprite.visibleOutOfFFOV = false;
		//the field of view is worked out again (with the broken doors), the rat shows only if seen
		Dungeon.observe();
		if (Camera.main != null && Dungeon.hero.sprite != null) {
			Camera.main.panFollow( Dungeon.hero.sprite, 20f );
		}
		spend( TICK );
		next();
	}

	//3rd shake: the door breaks and the rat runs out, stopping right in front of it
	private void burstThroughPurple( Runnable then ) {
		breakDoor( Boss3Level.PURPLE_DOOR );
		int from = pos;
		moveTo( PURPLE_FRONT );
		if (sprite == null) {
			then.run();
			return;
		}
		sprite.turnTo( from, Boss3Level.PINK_DOOR );
		runAnim( true );
		slide( sprite.worldToCamera( from ), sprite.worldToCamera( PURPLE_FRONT ), BURST_TIME, false, () -> {
			runAnim( false );
			then.run();
		} );
	}

	//one ram at the pink door. backOff: first back away slowly to the purple door's front
	private void ram( boolean backOff, Runnable then ) {
		final int from = pos;
		moveTo( PINK_FRONT );
		if (sprite == null) {
			shake();
			then.run();
			return;
		}

		final PointF front = sprite.worldToCamera( PINK_FRONT );
		final PointF hit = new PointF( front.x + HIT_DEPTH * DungeonTilemap.SIZE, front.y );
		final PointF rushStart = sprite.worldToCamera( backOff ? PURPLE_FRONT : from );

		Runnable rush = () -> {
			runAnim( true );
			slide( rushStart, hit, RUSH_TIME, false, () -> {
				shake();
				runAnim( false );
				slide( hit, front, BOUNCE_TIME, true, then );
			} );
		};

		if (backOff) {
			//backing off: it keeps facing the door
			slide( new PointF( sprite.x, sprite.y ), rushStart, BACK_TIME, true, rush );
		} else {
			rush.run();
		}
	}

	//the logical position (the sprite is moved by hand)
	private void moveTo( int cell ) {
		if (cell == pos || Actor.findChar( cell ) != null) return;
		pos = cell;
		Dungeon.level.occupyCell( this );
	}

	private void breakDoor( int cell ) {
		Level.set( cell, Terrain.EMPTY );
		GameScene.updateMap( cell );
		CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 8 );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
	}

	private void shake() {
		PixelScene.shake( SHAKE_MAG, SHAKE_TIME );
	}

	private void runAnim( boolean run ) {
		if (sprite instanceof LabRatSprite) {
			if (run) ((LabRatSprite)sprite).playRun();
			else     ((LabRatSprite)sprite).playIdle();
		}
	}

	private PointF heroCenter() {
		if (Dungeon.hero.sprite != null) return Dungeon.hero.sprite.center();
		return DungeonTilemap.tileCenterToWorld( Dungeon.hero.pos );
	}

	//---- real-time helpers ----

	private Gizmo host() {
		return sprite != null ? sprite.parent : null;
	}

	private void later( float time, final Runnable what ) {
		if (host() == null) {
			what.run();
			return;
		}
		sprite.parent.add( new Delayer( time ) {
			@Override
			protected void onComplete() {
				what.run();
			}
		} );
	}

	//smooth start and smooth stop
	private static float easeInOut( float p ) {
		return p < 0.5f ? 2 * p * p : 1 - (-2 * p + 2) * (-2 * p + 2) / 2;
	}

	//the camera glides from one point to another, slow - fast - slow
	private void glideCamera( final PointF from, final PointF to, float time, final Runnable then ) {
		if (Camera.main == null || host() == null) {
			then.run();
			return;
		}
		sprite.parent.add( new Tweener( Camera.main, time ) {
			@Override
			protected void updateValues( float progress ) {
				float p = easeInOut( progress );
				Camera.main.snapTo( from.x + (to.x - from.x) * p, from.y + (to.y - from.y) * p );
			}

			@Override
			protected void onComplete() {
				then.run();
			}
		} );
	}

	//the sprite slides between two points. eased: slow - fast - slow, otherwise steady
	private void slide( final PointF from, final PointF to, float time, final boolean eased, final Runnable then ) {
		if (sprite == null || host() == null) {
			then.run();
			return;
		}
		sprite.parent.add( new Tweener( sprite, time ) {
			@Override
			protected void updateValues( float progress ) {
				float p = eased ? easeInOut( progress ) : progress;
				sprite.x = from.x + (to.x - from.x) * p;
				sprite.y = from.y + (to.y - from.y) * p;
			}

			@Override
			protected void onComplete() {
				then.run();
			}
		} );
	}

	private static final String INTRO_DONE = "intro_done";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INTRO_DONE, introDone );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		introDone = bundle.getBoolean( INTRO_DONE );
	}
}
