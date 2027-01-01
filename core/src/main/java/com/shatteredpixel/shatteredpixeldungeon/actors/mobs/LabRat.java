package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Aftereffect;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.CardKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Boss3Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LabRatSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.PointF;

/**
 * The Lab Rat (boss3): a rat that got a huge speed from experiments and can't control it.
 *
 * Movement (after the opening scene), see act():
 *  - 4 actions per turn (it spends 4 turns in every turn). A step, a ram or a bump is one action.
 *    Every single step is picked at random relative to the way it is going, see pickHeading().
 *  - the picked cell has an obstacle (wall, statue): the rat takes 1 damage and is stunned for
 *    1-2 actions (the stun is counted in actions, so it is used up by the actions that are left,
 *    and what is left of the turn goes on after it). Afterwards the old way is forgotten and the
 *    next step goes in a new way picked among the ways it can go.
 *  - the hero is there: the hero takes 5 damage, the rat turns around (the way it goes is
 *    reversed) and its turn ends. It never attacks the hero otherwise.
 *  - a door is there: door mode. One ram per action (the same ram as in the opening scene), 3 in
 *    all; the 3rd breaks the door and the rat runs through it, then it is stunned for 3 actions.
 *    After that, 2 turns with 1 action, 1 turn with 2 actions, then 4 again.
 *  - the paralysis of the paralytic dart is the one exception: it counts real turns (4), and the
 *    rat does nothing at all in them.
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
		HP = HT = 50;
		EXP = 0;
		//a fixed stat (floors will scale it later). It is twice the accuracy of a level 1 hero without any
		// effects (10), so a plain hit lands 10/(2*20) = 25% of the time. A surprise attack or a paralysed
		// rat has 0 evasion (Mob.defenseSkill), so those always hit.
		defenseSkill = 20;

		state = PASSIVE;

		properties.add( Property.BOSS );
	}

	private boolean introDone = false;
	//true while the opening scene runs (the rat is then drawn even where the hero can't see)
	private boolean introRunning = false;

	//the way the rat is going: 0 = up, then clockwise in steps of 45 degrees (1 = up-right,
	// 2 = right, 3 = down-right, 4 = down, 5 = down-left, 6 = left, 7 = up-left)
	private int heading = 2;
	//true after it bumped into an obstacle: the next step forgets the old way and picks a new
	// one, among the ways it can actually go
	private boolean rerollHeading = false;
	private static final int[] DX = { 0, 1, 1, 1, 0, -1, -1, -1 };
	private static final int[] DY = { -1, -1, 0, 1, 1, 1, 0, -1 };

	//door mode: the door it is breaking (-1 = none), the cell in front of it, which way it goes
	// through it, and how many rams it has done
	private int doorCell = -1;
	private int doorFront = -1;
	private int doorDx = 0, doorDy = 0;
	private int doorRams = 0;
	//turns left of the slow-down after a door (3 = 1 action, 1 action, 2 actions, then normal)
	private int recoverTurns = 0;

	//actions it has in a turn, and how many are left in this one
	private static final int ACTIONS = 4;
	private int actionsLeft = 0;
	//actions it is still stunned for (its own stuns are counted in actions, not in turns)
	private int stunActions = 0;
	private static final int DOOR_STUN_ACTIONS = 3;

	//Set when a game is loaded that was saved in the middle of the opening scene: the scene is
	// skipped on the next turn (see restoreFromBundle)
	private boolean skipIntro = false;

	@Override
	protected boolean act() {
		if (skipIntro) {
			skipIntro = false;
			finishIntroNow();
		}
		if (!introDone && heroCrossedLine()) {
			introDone = true;
			introRunning = true;
			Dungeon.hero.interrupt();
			runIntro();
			//the scene ends the turn itself with next()
			return false;
		}
		if (!introDone) {
			return super.act();
		}

		//after the opening scene: its own movement (the scene functions end the turn themselves)
		if (!isAlive()) return super.act();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
		regenerate();
		if (paralysed > 0) {
			spend( TICK );
			return true;
		}
		actionsLeft = actionsThisTurn();
		nextAction();
		return false;
	}

	//natural regeneration: 1 HP every turn (every 3 turns in the aftereffect, none in the anesthesia)
	private static final int REGEN_TURNS = 1;
	private static final int REGEN_TURNS_AFTEREFFECT = 3;
	//the aftereffect makes it 33% slower
	private static final float AFTEREFFECT_SPEED = 0.67f;
	private int regenCounter = 0;

	private void regenerate() {
		//no regeneration while it is paralysed by the anesthetic round (only that paralysis)
		if (buff( Anesthesia.class ) != null) return;

		int turns = buff( Aftereffect.class ) != null ? REGEN_TURNS_AFTEREFFECT : REGEN_TURNS;
		if (++regenCounter < turns) return;
		regenCounter = 0;
		if (HP < HT) HP++;
	}

	//Goes on with the next action of this turn (the action functions call it when they are done).
	// Stunned actions are used up first.
	private void nextAction() {
		while (actionsLeft > 0 && stunActions > 0) {
			stunActions--;
			actionsLeft--;
		}
		if (stunActions <= 0) stunFx( false );
		if (actionsLeft <= 0) {
			endTurn();
			return;
		}
		actionsLeft--;
		if (doorCell != -1) {
			doorAction();
		} else {
			moveAction();
		}
	}

	private void stun( int actions ) {
		stunActions = actions;
		stunFx( true );
	}

	//the paralysed look while the rat is in its own stun
	private void stunFx( boolean on ) {
		if (sprite == null) return;
		if (on) sprite.add( CharSprite.State.PARALYSED );
		else if (paralysed <= 0) sprite.remove( CharSprite.State.PARALYSED );
	}

	//The rat never notices the hero (enemySeen stays false), which the normal rule takes as "not seen",
	// so every hit was a surprise attack. Like the Knight: it is surprised while it is paralysed (the
	// anesthesia or its own stun), or when the hero is invisible. Not in the aftereffect.
	@Override
	public boolean surprisedBy( Char enemy, boolean attacking ) {
		if (enemy != Dungeon.hero) return false;
		if (attacking && !enemy.canSurpriseAttack()) return false;
		return buff( Paralysis.class ) != null || stunActions > 0 || enemy.invisible > 0;
	}

	//a stunned rat can be hit for sure, like a paralysed one
	@Override
	public int defenseSkill( Char enemy ) {
		if (stunActions > 0) return 0;
		return super.defenseSkill( enemy );
	}

	private boolean heroCrossedLine() {
		if (!(Dungeon.level instanceof Boss3Level) || Dungeon.hero == null) return false;
		return Dungeon.hero.pos / Dungeon.level.width() < Boss3Level.MINT_ROW;
	}

	//it never notices the hero: it just runs around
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

	//the width of the floor it is on (the rat can also be summoned on other floors)
	private int width() {
		return Dungeon.level.width();
	}

	//summoned by the test controller: no opening scene, it just starts running
	public void skipIntro() {
		introDone = true;
		heading = 2;
	}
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

	//The opening scene is skipped: what it leaves behind, at once. Both doors are broken and the
	// rat is on the other side of the pink door.
	private void finishIntroNow() {
		introRunning = false;
		if (Dungeon.level instanceof Boss3Level) {
			for (int door : new int[]{ Boss3Level.PURPLE_DOOR, Boss3Level.PINK_DOOR }) {
				if (Dungeon.level.map[door] != Terrain.EMPTY) {
					Level.set( door, Terrain.EMPTY );
					GameScene.updateMap( door );
				}
			}
			moveTo( PINK_BEYOND );
			if (sprite != null) {
				sprite.place( pos );
				runAnim( false );
				updateVisible();
			}
		}
		heading = 2;
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
		Dungeon.observe();
	}

	private void endIntro() {
		introRunning = false;
		//it goes on in the direction it ran through the pink door
		heading = 2;
		BossHealthBar.assignBoss( this );
		//the field of view is worked out again (with the broken doors), the rat shows only if seen
		Dungeon.observe();
		if (Camera.main != null && Dungeon.hero.sprite != null) {
			Camera.main.panFollow( Dungeon.hero.sprite, 20f );
		}
		spend( TICK );
		next();
	}

	//One ram at a door, from where the rat stands (in line with the door, on any side): it backs
	// off a few pixels slowly, then rushes forward fast and hits the door (shake, then onHit,
	// which may break the door), and then goes to 'settle' (the cell in front of the door; when
	// the door breaks it runs on through it).
	private void ram( final int door, final int settle, final Runnable onHit, final Runnable then ) {
		//out of everybody's sight (and not in the opening scene): no need to animate it
		boolean seen = introRunning || Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[door];
		if (sprite == null || host() == null || !seen) {
			if (seen) shake();
			if (onHit != null) onHit.run();
			moveTo( settle );
			if (sprite != null) {
				sprite.place( pos );
				updateVisible();
			}
			then.run();
			return;
		}

		//a ram that breaks the door (it has onHit) ends on the other side of the door
		final boolean crossing = onHit != null;
		final int dx = Integer.signum( door % width() - pos % width() );
		final int dy = Integer.signum( door / width() - pos / width() );
		sprite.turnTo( pos, door );

		final float size = DungeonTilemap.SIZE;
		final PointF start = new PointF( sprite.x, sprite.y );
		final PointF back = new PointF( start.x - dx * BACK_PIXELS, start.y - dy * BACK_PIXELS );
		final PointF front = sprite.worldToCamera( door - dx - dy * width() );
		final PointF hit = new PointF( front.x + dx * HIT_DEPTH * size, front.y + dy * HIT_DEPTH * size );
		final PointF rest = sprite.worldToCamera( settle );

		runAnim( false );
		slide( start, back, BACK_TIME, true, () -> {
			runAnim( true );
			float rushTime = Math.max( RUSH_MIN_TIME, dist( back, hit ) / RUSH_SPEED );
			slide( back, hit, rushTime, false, () -> {
				shake();
				if (onHit != null) onHit.run();
				updateVisible();

				//the door broke: the rat keeps running through it, to the other side.
				// Otherwise it goes back to its spot in front of the door.
				float returnTime;
				if (crossing) {
					returnTime = Math.max( RETURN_MIN_TIME, dist( hit, rest ) / RUSH_SPEED );
				} else {
					runAnim( false );
					returnTime = Math.max( RETURN_MIN_TIME, dist( hit, rest ) / RETURN_SPEED );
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

	private static float dist( PointF a, PointF b ) {
		float x = b.x - a.x;
		float y = b.y - a.y;
		return (float)Math.sqrt( x * x + y * y );
	}

	//---- the movement after the opening scene ----

	//seconds a single step takes on screen
	private static final float STEP_TIME = 0.08f;
	//how far into what it bumps the rat goes (in tiles), and how long that takes
	private static final float BUMP_DEPTH = 0.5f;
	private static final float BUMP_TIME = 0.08f;

	private static final int OBSTACLE_DAMAGE = 1;
	private static final int HERO_DAMAGE = 5;

	//actions in this turn: 4 normally; after a door: 1, 1, 2 and then 4 again
	private int actionsThisTurn() {
		int n = recoverTurns >= 2 ? 1 : (recoverTurns == 1 ? 2 : ACTIONS);
		if (recoverTurns > 0) recoverTurns--;

		//in the aftereffect it has 33% fewer actions; the part that is left over is kept for the next turn
		if (buff( Aftereffect.class ) != null) {
			float actions = n * AFTEREFFECT_SPEED + actionCarry;
			n = (int)actions;
			actionCarry = actions - n;
		} else {
			actionCarry = 0f;
		}
		return n;
	}

	private float actionCarry = 0f;

	//the way of the next step, picked again for every step relative to the way it is going:
	// ahead 30%, each front diagonal 20%, each side 10%, each rear diagonal 5%, straight back 0%
	// A way that leads into a wall/statue has half of its chance; the chance that is lost is not given
	// to the other ways. A way into a door gets all the lost chance (shared if there are several doors).
	// If the roll lands on a lost chance, it is rolled again.
	private int pickHeading() {
		final int[] turns = { 0, 1, -1, 2, -2, 3, -3 };
		final float[] base = { 30, 20, 20, 10, 10, 5, 5 };
		float[] w = new float[7];
		boolean[] door = new boolean[7];
		float lost = 0;
		int doors = 0;
		Level level = Dungeon.level;

		//the ways that lead on the shortest road to a door get more chance (the rest is scaled so that
		// the chances still add up to 100 before walls are looked at)
		boolean[] guide = doorGuide();
		float[] start = new float[7];
		float total = 0;
		for (int i = 0; i < 7; i++) {
			start[i] = base[i] * (guide[(heading + turns[i] + 8) % 8] ? GUIDE_BOOST : 1f);
			total += start[i];
		}

		for (int i = 0; i < 7; i++) {
			int h = (heading + turns[i] + 8) % 8;
			int cell = pos + DX[h] + DY[h] * width();
			base[i] = start[i] * 100f / total;
			w[i] = base[i];
			if (isDoor( cell )) {
				door[i] = true;
				doors++;
			} else if (!level.passable[cell]) {
				w[i] = base[i] / 2f;
				lost += base[i] - w[i];
			}
		}
		if (doors > 0) {
			for (int i = 0; i < 7; i++) {
				if (door[i]) w[i] += lost / doors;
			}
		}
		while (true) {
			float r = Random.Float( 100f );
			for (int i = 0; i < 7; i++) {
				if (r < w[i]) return (heading + turns[i] + 8) % 8;
				r -= w[i];
			}
			//landed on a lost chance: roll again
		}
	}

	//A new way after an obstacle: the old way is forgotten and one of the ways it can go (a free
	// cell, no wall/statue/door/char) is picked, all equally likely. Only if there is none, the
	// normal random pick is used.
	private int pickOpenHeading() {
		boolean[] guide = doorGuide();
		int[] open = new int[8];
		float[] weight = new float[8];
		float total = 0;
		int n = 0;
		for (int i = 0; i < 8; i++) {
			int cell = pos + DX[i] + DY[i] * width();
			if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null) {
				open[n] = i;
				weight[n] = guide[i] ? GUIDE_BOOST : 1f;
				total += weight[n];
				n++;
			}
		}
		if (n == 0) return pickHeading();
		float r = Random.Float( total );
		for (int k = 0; k < n; k++) {
			if (r < weight[k]) return open[k];
			r -= weight[k];
		}
		return open[n - 1];
	}

	//how much more likely a way is that leads on the shortest road to a door it can break
	private static final float GUIDE_BOOST = 3f;

	//Which of the 8 ways are the first step of a shortest road to a door that can be broken.
	// The road is searched from every such door outwards over the cells it can walk on.
	private boolean[] doorGuide() {
		boolean[] guide = new boolean[8];
		Level level = Dungeon.level;
		int w = width();
		int len = level.length();

		int[] dist = new int[len];
		java.util.Arrays.fill( dist, -1 );
		int[] queue = new int[len];
		int head = 0, tail = 0;
		for (int c = 0; c < len; c++) {
			if (!isDoor( c )) continue;
			//only doors with a way through (cells on both sides) can be broken
			boolean through = (level.passable[c - 1] && level.passable[c + 1])
					|| (c - w >= 0 && c + w < len && level.passable[c - w] && level.passable[c + w]);
			if (!through) continue;
			dist[c] = 0;
			queue[tail++] = c;
		}
		if (tail == 0) return guide;

		while (head < tail) {
			int c = queue[head++];
			int cx = c % w, cy = c / w;
			for (int i = 0; i < 8; i++) {
				int nx = cx + DX[i], ny = cy + DY[i];
				if (nx < 0 || ny < 0 || nx >= w || ny >= level.height()) continue;
				int n = nx + ny * w;
				if (dist[n] != -1 || !level.passable[n]) continue;
				dist[n] = dist[c] + 1;
				queue[tail++] = n;
			}
		}

		int here = dist[pos];
		if (here <= 0) return guide;
		for (int i = 0; i < 8; i++) {
			int n = pos + DX[i] + DY[i] * w;
			if (n >= 0 && n < len && dist[n] != -1 && dist[n] == here - 1) guide[i] = true;
		}
		return guide;
	}

	private static int headingOf( int dx, int dy ) {
		for (int i = 0; i < 8; i++) {
			if (DX[i] == dx && DY[i] == dy) return i;
		}
		return 2;
	}

	private void endTurn() {
		runAnim( false );
		updateVisible();
		spend( TICK );
		next();
	}

	private boolean isDoor( int cell ) {
		int t = Dungeon.level.map[cell];
		//the orange door is left alone for now (its mechanism comes later)
		return (t == Terrain.LOCKED_DOOR || t == Terrain.DOOR) && cell != Boss3Level.ORANGE_DOOR;
	}

	//one action: a step (or a bump into something)
	private void moveAction() {
		final int h;
		if (rerollHeading) {
			rerollHeading = false;
			h = pickOpenHeading();
		} else {
			h = pickHeading();
		}
		final int target = pos + DX[h] + DY[h] * width();
		Level level = Dungeon.level;

		Char other = Actor.findChar( target );
		if (other == Dungeon.hero) {
			//runs into the hero: damage, turns around, and the turn is over
			bump( target, () -> {
				Dungeon.hero.damage( HERO_DAMAGE, this );
				heading = (h + 4) % 8;
			}, this::endTurn );
		} else if (isDoor( target ) && startDoorMode( target )) {
			//door mode starts with a ram right now
			doorAction();
		} else if (other != null || !level.passable[target]) {
			//an obstacle: damage and stun (the rest of the turn goes on after the stun)
			bump( target, () -> {
				damage( OBSTACLE_DAMAGE, this );
				shakeSmall();
			}, () -> {
				if (!isAlive()) {
					endTurn();
					return;
				}
				stun( Random.IntRange( 1, 2 ) );
				//after the stun it picks a new way (one it can go)
				rerollHeading = true;
				nextAction();
			} );
		} else {
			heading = h;
			stepTo( target, this::nextAction );
		}
	}

	//one cell
	private void stepTo( int target, final Runnable then ) {
		int from = pos;
		boolean seen = Dungeon.level.heroFOV[from] || Dungeon.level.heroFOV[target];
		moveTo( target );

		if (sprite == null || host() == null || !seen) {
			if (sprite != null) {
				sprite.place( pos );
				updateVisible();
			}
			then.run();
			return;
		}
		sprite.turnTo( from, target );
		runAnim( true );
		slide( sprite.worldToCamera( from ), sprite.worldToCamera( target ), STEP_TIME, false, then );
	}

	//Runs half a cell into the cell 'at' and back (it doesn't move). onImpact happens at the
	// moment of the hit.
	private void bump( int at, final Runnable onImpact, final Runnable then ) {
		boolean seen = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[at];
		if (sprite == null || host() == null || !seen) {
			onImpact.run();
			then.run();
			return;
		}

		int dx = Integer.signum( at % width() - pos % width() );
		int dy = Integer.signum( at / width() - pos / width() );
		sprite.turnTo( pos, at );
		final PointF start = sprite.worldToCamera( pos );
		final float size = DungeonTilemap.SIZE;
		final PointF hit = new PointF( start.x + dx * BUMP_DEPTH * size, start.y + dy * BUMP_DEPTH * size );

		runAnim( true );
		slide( start, hit, BUMP_TIME, false, () -> {
			onImpact.run();
			runAnim( false );
			slide( hit, start, BUMP_TIME * 2, true, then );
		} );
	}

	private void shakeSmall() {
		//only if somebody can see it
		if (Dungeon.level.heroFOV[pos]) {
			PixelScene.shake( 1.5f, 0.2f );
		}
	}

	//---- door mode ----

	//Starts door mode on 'door' if the rat can get in front of it, in line with it. Returns
	// false if it can't (then the door counts as an obstacle).
	private boolean startDoorMode( int door ) {
		Level level = Dungeon.level;
		boolean eastWest = level.passable[door - 1] && level.passable[door + 1];

		int dx = 0, dy = 0, front;
		if (eastWest) {
			int side = Integer.signum( pos % width() - door % width() );
			if (side == 0) return false;
			dx = -side;
			front = door + side;
		} else {
			int side = Integer.signum( pos / width() - door / width() );
			if (side == 0) return false;
			dy = -side;
			front = door + side * width();
		}
		if (!level.passable[front]) return false;
		Char there = Actor.findChar( front );
		if (there != null && there != this) return false;

		doorCell = door;
		doorFront = front;
		doorDx = dx;
		doorDy = dy;
		doorRams = 0;
		return true;
	}

	//one action of door mode: one ram (the 3rd one breaks the door and goes through it)
	private void doorAction() {
		final int door = doorCell;
		doorRams++;
		final boolean last = doorRams >= 3;

		int beyond = door + doorDx + doorDy * width();
		Char there = Actor.findChar( beyond );
		final int settle = !last ? doorFront
				: ((Dungeon.level.passable[beyond] && (there == null || there == this)) ? beyond : door);

		Runnable doRam = () -> ram( door, settle, last ? () -> breakDoor( door ) : null, () -> {
			if (last) {
				heading = headingOf( doorDx, doorDy );
				doorCell = -1;
				doorRams = 0;
				recoverTurns = 3;
				stun( DOOR_STUN_ACTIONS );
			}
			nextAction();
		} );

		//first get in line, right in front of the door (it is next to it, maybe diagonally)
		if (pos != doorFront) {
			stepTo( doorFront, doRam );
		} else {
			doRam.run();
		}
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
	private static final String INTRO_RUNNING = "intro_running";
	private static final String HEADING = "heading";
	private static final String REROLL = "reroll_heading";
	private static final String DOOR_CELL = "door_cell";
	private static final String DOOR_FRONT = "door_front";
	private static final String DOOR_DX = "door_dx";
	private static final String DOOR_DY = "door_dy";
	private static final String DOOR_RAMS = "door_rams";
	private static final String RECOVER_TURNS = "recover_turns";
	private static final String STUN_ACTIONS = "stun_actions";
	private static final String REGEN_COUNTER = "regen_counter";

	@Override
	public void die( Object cause ) {
		//the card key (a temporary picture for now)
		Dungeon.level.drop( new CardKey(), pos ).sprite.drop( pos );
		super.die( cause );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INTRO_DONE, introDone );
		bundle.put( INTRO_RUNNING, introRunning );
		bundle.put( HEADING, heading );
		bundle.put( REROLL, rerollHeading );
		bundle.put( DOOR_CELL, doorCell );
		bundle.put( DOOR_FRONT, doorFront );
		bundle.put( DOOR_DX, doorDx );
		bundle.put( DOOR_DY, doorDy );
		bundle.put( DOOR_RAMS, doorRams );
		bundle.put( RECOVER_TURNS, recoverTurns );
		bundle.put( STUN_ACTIONS, stunActions );
		bundle.put( REGEN_COUNTER, regenCounter );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		introDone = bundle.getBoolean( INTRO_DONE );
		//saved in the middle of the opening scene: the scene is skipped
		skipIntro = bundle.getBoolean( INTRO_RUNNING );
		heading = bundle.contains( HEADING ) ? bundle.getInt( HEADING ) : 2;
		rerollHeading = bundle.getBoolean( REROLL );
		doorCell = bundle.contains( DOOR_CELL ) ? bundle.getInt( DOOR_CELL ) : -1;
		doorFront = bundle.contains( DOOR_FRONT ) ? bundle.getInt( DOOR_FRONT ) : -1;
		doorDx = bundle.getInt( DOOR_DX );
		doorDy = bundle.getInt( DOOR_DY );
		doorRams = bundle.getInt( DOOR_RAMS );
		recoverTurns = bundle.getInt( RECOVER_TURNS );
		stunActions = bundle.getInt( STUN_ACTIONS );
		regenCounter = bundle.getInt( REGEN_COUNTER );
	}
}
