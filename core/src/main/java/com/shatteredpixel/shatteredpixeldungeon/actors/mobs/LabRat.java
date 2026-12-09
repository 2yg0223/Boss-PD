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
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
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
 *  - the rat starts right in front of the purple door (in its room, out of sight)
 *  - the camera glides to the middle between the purple and the pink door
 *  - the screen shakes twice, then the rat rams the purple door (3rd shake) and breaks it, and
 *    ends up in front of the broken door
 *  - 2 seconds of nothing
 *  - it rams the pink door 3 times; every ram is: back off 3 pixels slowly, rush forward fast, hit
 *    (screen shake); the 3rd breaks the pink door and the rat runs on through it, to the other side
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
	//the pause before the pink door rams
	private static final float WAIT_TIME = 2f;

	//the ram, the same for every door: in front of the door it backs off a little (slowly),
	// then rushes forward (fast) and hits
	private static final float BACK_PIXELS = 3f;
	private static final float BACK_TIME = 0.6f;
	private static final float RUSH_SPEED = 260f;   //pixels per second
	private static final float RUSH_MIN_TIME = 0.12f;
	//how far into the door the rat's head goes when it hits (in tiles)
	private static final float HIT_DEPTH = 0.35f;
	//going back to its spot after the hit
	private static final float RETURN_SPEED = 150f; //pixels per second
	private static final float RETURN_MIN_TIME = 0.15f;

	private static final int W = Boss3Level.W;
	//in front of the purple door (the corridor side), and in front of the pink door
	private static final int PURPLE_FRONT = Boss3Level.PURPLE_DOOR + 1;
	private static final int PINK_FRONT = Boss3Level.PINK_DOOR - 1;
	//the other side of the pink door (where the rat ends up once it breaks)
	private static final int PINK_BEYOND = Boss3Level.PINK_DOOR + 1;
	//the middle between the two doors
	private static final int MIDDLE = (Boss3Level.PURPLE_DOOR + Boss3Level.PINK_DOOR) / 2;

	//Nothing hidden is shown: the rat is drawn only on cells the hero really sees (see
	// updateVisible), so it stays out of sight in its room until the purple door is broken.
	private void runIntro() {
		//the hero stands still during the scene (no walking animation)
		Cutscene.freezeHero();
		final PointF heroView = heroCenter();
		final PointF middle = DungeonTilemap.tileCenterToWorld( MIDDLE );

		glideCamera( heroView, middle, CAM_TIME, () ->
		later( SHAKE_GAP, () -> {
			shake();
			later( SHAKE_GAP, () -> {
				shake();
				later( SHAKE_GAP, () ->
				//the 3rd shake is the rat hitting the purple door, which breaks
				ram( Boss3Level.PURPLE_DOOR, PURPLE_FRONT, () -> breakDoor( Boss3Level.PURPLE_DOOR ), () ->
				later( WAIT_TIME, () ->
				ram( Boss3Level.PINK_DOOR, PINK_FRONT, null, () ->
				later( 0.5f, () ->
				ram( Boss3Level.PINK_DOOR, PINK_FRONT, null, () ->
				later( 0.5f, () ->
				ram( Boss3Level.PINK_DOOR, PINK_BEYOND, () -> breakDoor( Boss3Level.PINK_DOOR ), () ->
				later( 0.8f, () ->
				glideCamera( middle, heroCenter(), CAM_TIME, this::endIntro ) ) ) ) ) ) ) ) ) );
			} );
		} ) );
	}

	private void endIntro() {
		//the field of view is worked out again (with the broken doors), the rat shows only if seen
		Dungeon.observe();
		if (Camera.main != null && Dungeon.hero.sprite != null) {
			Camera.main.panFollow( Dungeon.hero.sprite, 20f );
		}
		spend( TICK );
		next();
	}

	//One ram at a door, from where the rat stands: it backs off a few pixels slowly, then rushes
	// forward fast and hits the door (shake, then onHit, which may break the door), and then
	// goes to 'settle' (the cell in front of the door, or beyond it once the door is broken).
	private void ram( final int door, final int settle, final Runnable onHit, final Runnable then ) {
		if (sprite == null || host() == null) {
			shake();
			if (onHit != null) onHit.run();
			moveTo( settle );
			then.run();
			return;
		}

		//a ram that breaks the door (it has onHit) ends on the other side of the door
		final boolean crossing = onHit != null;
		final int dir = Integer.signum( door % W - pos % W );
		sprite.turnTo( pos, door );

		final PointF start = new PointF( sprite.x, sprite.y );
		final PointF back = new PointF( start.x - dir * BACK_PIXELS, start.y );
		final PointF front = sprite.worldToCamera( door - dir );
		final PointF hit = new PointF( front.x + dir * HIT_DEPTH * DungeonTilemap.SIZE, front.y );
		final PointF rest = sprite.worldToCamera( settle );

		runAnim( false );
		slide( start, back, BACK_TIME, true, () -> {
			runAnim( true );
			float rushTime = Math.max( RUSH_MIN_TIME, Math.abs( hit.x - back.x ) / RUSH_SPEED );
			slide( back, hit, rushTime, false, () -> {
				shake();
				if (onHit != null) onHit.run();
				updateVisible();

				//the door broke: the rat keeps running through it, to the other side.
				// Otherwise it goes back to its spot in front of the door.
				float returnTime;
				if (crossing) {
					returnTime = Math.max( RETURN_MIN_TIME, Math.abs( hit.x - rest.x ) / RUSH_SPEED );
				} else {
					runAnim( false );
					returnTime = Math.max( RETURN_MIN_TIME, Math.abs( hit.x - rest.x ) / RETURN_SPEED );
				}
				slide( hit, rest, returnTime, !crossing, () -> {
					runAnim( false );
					moveTo( settle );
					updateVisible();
					then.run();
				} );
			} );
		} );
	}

	//The sprite is moved by hand, so it is shown or hidden by the cell it is over: only on cells
	// in the hero's field of view.
	private void updateVisible() {
		if (sprite == null || Dungeon.level == null) return;
		int x = (int)((sprite.x + sprite.width() / 2f) / DungeonTilemap.SIZE);
		int y = (int)((sprite.y + sprite.height()) / DungeonTilemap.SIZE);
		if (x < 0 || y < 0 || x >= Dungeon.level.width() || y >= Dungeon.level.height()) return;
		sprite.visible = Dungeon.level.heroFOV[x + y * Dungeon.level.width()];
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
		Dungeon.observe();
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
				updateVisible();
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
