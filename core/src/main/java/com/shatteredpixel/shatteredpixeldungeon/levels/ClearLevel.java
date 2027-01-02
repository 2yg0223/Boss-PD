package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.HintNote;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CageTrap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.CityAltar;
import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.PrisonCage;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * First floor of a set: the clear room (hint or consumable). 9x9, bullet-shaped (square top, round bottom).
 *
 * Its way up leads back to the boss floor of the previous set (or the start floor). That
 * way stays open until the hero has made the choice here; after that it is closed.
 */
public class ClearLevel extends SetFloorLevel {

	private static final String CHOSEN = "chosen";
	private static final String SIDE_LEFT = "side_left";
	private static final String CAGE_CLOSED = "cage_closed";
	private static final String HINT_ARMED = "hint_armed";
	private static final String COLLAPSED = "collapsed";

	//true once the hero has made the choice of this room, the way back is closed from then on
	private boolean chosen = false;

	//layout, set in build() (and restored from the bundle)
	private boolean sideLeft = false;
	//the passage between the hint room (the bullet room with the altar) and the item room (the side room)
	// is closed with cages
	private boolean cageClosed = false;
	//the hint note was taken: on the next action of the hero the room collapses (walls cover the edges, the exit opens)
	private boolean hintArmed = false;
	private boolean collapsed = false;
	//last cells the hero stepped on (not saved), to know which room it came from when the cages close
	private final java.util.ArrayList<Integer> heroTrail = new java.util.ArrayList<>();

	@Override
	protected int roomWidth() {
		return 9;
	}

	@Override
	protected int roomHeight() {
		return 9;
	}

	//bullet shape (like a U): a square top and a round bottom. The round part is the lower half of
	// an ellipse, so for the 9x9 room: 4 rows of square on top, then rows 9, 9, 7, 7, 3 wide.
	//A side room (SIDE_W wide, SIDE_H tall) is attached to the left or right of it, chosen at random.
	// It is joined by a 2 cell wide opening in the wall between them (plain floor, no door).
	private static final int SIDE_W = 5;
	private static final int SIDE_H = 4;

	//Which side the side room is on for a set. Random, but never 4 times in a row on the same side:
	// after 3 equal sides the next one is the opposite. It is worked out from the seed alone, going through
	// the sets from the first one, so it doesn't depend on which floors were visited. With the "test" seed
	// the sides alternate instead (odd sets left, even sets right).
	public static boolean sideLeftOfSet( int set ) {
		if (Dungeon.isTestSeed()) {
			return set % 2 == 1;
		}
		boolean side = false;
		int run = 0;
		for (int i = 1; i <= set; i++) {
			Random.pushGenerator( Dungeon.seed + i * 7919L );
			boolean next = Random.Int( 2 ) == 0;
			Random.popGenerator();
			if (i > 1 && run >= 3 && next == side) {
				next = !next;
			}
			run = (i > 1 && next == side) ? run + 1 : 1;
			side = next;
		}
		return side;
	}

	@Override
	protected boolean build() {
		int w = roomWidth();
		int h = roomHeight();

		sideLeft = sideLeftOfSet( BossShuffle.setOf( Dungeon.depth ) );

		//layout along x: wall, [side room, wall,] main room, wall   or   wall, main room, wall [, side room, wall]
		int mainX = mainX();
		int sideX = sideLeft ? 1 + shift() : 1 + w + 1;

		//one more column on the outer side of the item room, so its outer wall isn't the (always solid) map edge
		int totalW = 1 + SIDE_W + 1 + w + 1 + 1;
		setSize( totalW, h + 4 );
		Painter.fill( this, 0, 0, totalW, h + 4, Terrain.WALL );

		//main room, bullet shape: rows of the round part; the square part has the rest
		int round = (h + 1) / 2;
		int squareRows = h - round;

		//the whole ellipse (twice as tall as its lower half), placed so that its lower half
		// ends at the last floor row
		Painter.fillEllipse( this, mainX, 2 + squareRows - round, w, round * 2, Terrain.EMPTY );

		//the upper half of the ellipse sticks out of the room into the wall rows above it
		Painter.fill( this, 0, 0, totalW, 2, Terrain.WALL );

		//the square part
		Painter.fill( this, mainX, 2, w, squareRows, Terrain.EMPTY );

		//side room, one row below the top of the square part
		Painter.fill( this, sideX, 3, SIDE_W, SIDE_H, Terrain.EMPTY );

		//the opening: the two middle cells of the wall column between the rooms
		int wallX = passageX();
		int openY = 3 + (SIDE_H - 2) / 2;
		Painter.fill( this, wallX, openY, 1, 2, Terrain.EMPTY );

		int cx = mainX + w / 2;

		int entrance = cx + (h + 2) * width();
		transitions.add( new LevelTransition( this, entrance, LevelTransition.Type.REGULAR_ENTRANCE ) );
		map[entrance] = Terrain.ENTRANCE;

		int exit = cx + 1 * width();
		transitions.add( new LevelTransition( this, exit, LevelTransition.Type.REGULAR_EXIT ) );
		//the exit is sealed (plain wall) until the hint note is taken, see collapse(), which opens it
		// and the cells beside it; the cells in front of it stay free
		map[exit] = Terrain.WALL;

		//iron traps: the 2 item room cells right in front of the passage
		int trapX = sideLeft ? sideX + SIDE_W - 1 : sideX;
		for (int ty = openY; ty < openY + 2; ty++) {
			int tc = trapX + ty * width();
			CageTrap trap = new CageTrap();
			trap.visible = true;
			setTrap( trap, tc );
			map[tc] = Terrain.TRAP;
		}

		//a way down in one wall of the item room, so it isn't a dead end: random place among the wall cells
		// around the room (top, bottom and the outer side; not the side of the passage)
		java.util.ArrayList<Integer> wallSpots = new java.util.ArrayList<>();
		for (int x = sideX; x < sideX + SIDE_W; x++) {
			wallSpots.add( x + 2 * width() );
			wallSpots.add( x + (3 + SIDE_H) * width() );
		}
		int outerX = sideLeft ? sideX - 1 : sideX + SIDE_W;
		for (int y = 3; y < 3 + SIDE_H; y++) {
			wallSpots.add( outerX + y * width() );
		}
		int itemExit = wallSpots.get( Random.Int( wallSpots.size() ) );
		transitions.add( new LevelTransition( this, itemExit, LevelTransition.Type.REGULAR_EXIT ) );
		map[itemExit] = Terrain.EXIT;

		//the altar (pedestal) for the boss hint note, 4 cells below the exit
		int altar = exit + 4 * width();
		//plain floor under it; the look comes from the custom tile, the rest (solid) from buildFlagMaps

		//drawn with the pedestal of the dwarven city
		CityAltar visual = new CityAltar();
		visual.pos( altar, this );
		customTiles.add( visual );

		return true;
	}

	//---- the hint note is taken: the room collapses ----

	//called when the hint note was picked up: the screen shakes, and the room collapses on the next action
	public void hintTaken() {
		if (hintArmed || collapsed) return;
		hintArmed = true;
		PixelScene.shake( 1.5f, 5f );
	}

	//called whenever the hero spends time (an action)
	public void heroActed() {
		if (hintArmed && !collapsed) {
			collapse();
		}
	}

	private void collapse() {
		collapsed = true;
		hintArmed = false;

		Hero hero = Dungeon.hero;
		int w = roomWidth();
		int cx = mainX() + w / 2;

		java.util.ArrayList<Integer> covered = new java.util.ArrayList<>();
		java.util.ArrayList<Integer> optional = new java.util.ArrayList<>();
		java.util.ArrayList<Integer> opened = new java.util.ArrayList<>();

		//always covered: the 3 cells in front of the entrance, the 4 cells in front of the passage
		java.util.HashSet<Integer> mandatory = new java.util.HashSet<>();
		for (int dx = -1; dx <= 1; dx++) {
			mandatory.add( entranceCell() - width() + dx );
		}
		int edgeX = sideLeft ? mainX() : mainX() + w - 1;
		for (int y = passageY() - 1; y <= passageY() + 2; y++) {
			mandatory.add( edgeX + y * width() );
		}

		//the cells that open: the exit and the cells right beside it (the cells in front of it are never covered)
		int exit = exitCell();
		opened.add( exit );
		opened.add( exit - 1 );
		opened.add( exit + 1 );
		java.util.HashSet<Integer> keepFree = new java.util.HashSet<>();
		for (int dx = -1; dx <= 1; dx++) {
			keepFree.add( exit + width() + dx );
		}

		//the edge of the hint room: floor cells next to a wall
		int altar = altarCell();
		for (int cell = 0; cell < length(); cell++) {
			if (!inHintRoom( cell ) || map[cell] != Terrain.EMPTY) continue;
			if (cell == altar || keepFree.contains( cell ) || (hero != null && cell == hero.pos)) continue;
			boolean edge = false;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c >= 0 && c < length() && map[c] == Terrain.WALL) {
					edge = true;
					break;
				}
			}
			if (!edge) continue;
			if (mandatory.contains( cell )) {
				covered.add( cell );
			} else if (Random.Int( 5 ) < 2) {
				optional.add( cell );
			}
		}

		covered.addAll( optional );

		//the way from the hero to the opened exit must stay free; if the random walls cut it, drop the random ones
		if (hero != null && !reachable( hero.pos, exit + width(), covered, opened )) {
			covered.removeAll( optional );
		}

		java.util.ArrayList<Integer> changed = new java.util.ArrayList<>();
		for (int c : covered) {
			Level.set( c, Terrain.WALL, this );
			changed.add( c );
		}
		for (int c : opened) {
			Level.set( c, c == exit ? Terrain.EXIT : Terrain.EMPTY, this );
			changed.add( c );
		}

		//the walls next to the changed cells are seen like the other edges of the room
		for (int c : changed) {
			discoverable[c] = true;
			for (int n : PathFinder.NEIGHBOURS8) {
				int nc = c + n;
				if (nc >= 0 && nc < length()) discoverable[nc] = true;
			}
		}

		//the tiles fall one after the other, in random order; the exit is the last one
		java.util.Collections.shuffle( changed, new java.util.Random( Random.Int() ) );
		changed.remove( Integer.valueOf( exit ) );
		changed.add( exit );
		float t = 0;
		for (final int c : changed) {
			t += Random.Float( 0.05f, 0.25f );
			Game.scene().add( new Delayer( t ) {
				@Override
				protected void onComplete() {
					GameScene.updateMap( c );
					CellEmitter.get( c ).start( Speck.factory( Speck.ROCK ), 0.07f, 10 );
					if (Random.Int( 3 ) == 0) {
						Sample.INSTANCE.play( Assets.Sounds.ROCKS );
					}
					Dungeon.observe();
				}
			} );
		}

		PixelScene.shake( 3, 1.5f );
		Dungeon.observe();
	}

	//is there a way from a cell to a target over floor, ignoring the cells that get covered and counting the ones that open
	private boolean reachable( int from, int to, java.util.ArrayList<Integer> covered, java.util.ArrayList<Integer> opened ) {
		boolean[] block = new boolean[length()];
		boolean[] open = new boolean[length()];
		for (int c : covered) block[c] = true;
		for (int c : opened) open[c] = true;

		boolean[] seen = new boolean[length()];
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( from );
		seen[from] = true;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			if (c == to) return true;
			for (int n : PathFinder.NEIGHBOURS8) {
				int nc = c + n;
				if (nc < 0 || nc >= length() || seen[nc] || block[nc]) continue;
				if (!(passable[nc] || open[nc])) continue;
				seen[nc] = true;
				queue.add( nc );
			}
		}
		return false;
	}

	//---- passage / cages ----

	private int passageX() {
		return sideLeft ? 1 + SIDE_W + shift() : 1 + roomWidth();
	}

	private int passageY() {
		return 3 + (SIDE_H - 2) / 2;
	}

	private boolean inPassage( int cell ) {
		int x = cell % width(), y = cell / width();
		return x == passageX() && (y == passageY() || y == passageY() + 1);
	}

	//true: the hint room (bullet room), false: the item room (side room)
	private boolean inHintRoom( int cell ) {
		int x = cell % width();
		int mainX = mainX();
		return x >= mainX && x < mainX + roomWidth();
	}

	@Override
	public void occupyCell( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ) {
		super.occupyCell( ch );
		if (ch == Dungeon.hero) {
			heroTrail.add( ch.pos );
			if (heroTrail.size() > 8) heroTrail.remove( 0 );
		}
	}

	public void disarmCageTraps() {
		for (int y = passageY(); y < passageY() + 2; y++) {
			int tc = (sideLeft ? 1 + SIDE_W - 1 + shift() : 1 + roomWidth() + 1) + y * width();
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap t = traps.get( tc );
			if (t instanceof CageTrap && t.active) {
				t.active = false;
				disarmTrap( tc );
			}
		}
	}

	//closes the passage with cages; a hero standing in it is pushed out first
	public void closeCage() {
		if (cageClosed) return;

		Hero hero = Dungeon.hero;
		if (hero != null && inPassage( hero.pos )) {
			//look back for the last cell outside the passage: the room the hero came from
			boolean cameFromHintRoom = true;
			for (int i = heroTrail.size() - 1; i >= 0; i--) {
				int c = heroTrail.get( i );
				if (!inPassage( c )) {
					cameFromHintRoom = inHintRoom( c );
					break;
				}
			}
			//came from the hint room -> pushed to the item room, and the other way round
			boolean toItemRoom = cameFromHintRoom;
			int dx = (toItemRoom == sideLeft) ? -1 : 1;
			int target = hero.pos + dx;
			int from = hero.pos;

			hero.sprite.move( from, target );
			hero.pos = target;
			occupyCell( hero );
			hero.interrupt();
		}

		cageClosed = true;
		applyCageFlags();

		for (int y = passageY(); y < passageY() + 2; y++) {
			PrisonCage cage = new PrisonCage();
			cage.pos( passageX() + y * width(), this );
			customTiles.add( cage );
			GameScene.add( cage, false );
		}

		Dungeon.observe();
	}

	//true for the cells closed with cages (items lying there are taken from next to them, like on the altar)
	public boolean isClosedCage( int cell ) {
		return cageClosed && inPassage( cell );
	}

	private void applyCageFlags() {
		if (!cageClosed) return;
		for (int y = passageY(); y < passageY() + 2; y++) {
			int c = passageX() + y * width();
			passable[c] = false;
			avoid[c] = false;
			solid[c] = true;
		}
	}

	//columns the layout is moved to the right by: when the item room is on the left, the extra column is on the left
	private int shift() {
		return sideLeft ? 1 : 0;
	}

	private int mainX() {
		return sideLeft ? 1 + SIDE_W + 1 + shift() : 1;
	}

	private int exitCell() {
		return mainX() + roomWidth() / 2 + width();
	}

	private int entranceCell() {
		return mainX() + roomWidth() / 2 + (roomHeight() + 2) * width();
	}

	//the altar: 4 cells below the way up (-1 if the level isn't built yet)
	public int altarCell() {
		if (length() == 0) return -1;
		return exitCell() + 4 * width();
	}

	//the altar can't be walked on (a solid pedestal); an item on it is taken from the cell next to it,
	// like the items on the statues (see Hero.isDeskItem)
	@Override
	public void buildFlagMaps() {
		super.buildFlagMaps();
		applyCageFlags();
		int altar = altarCell();
		if (altar != -1) {
			passable[altar] = false;
			avoid[altar] = false;
			solid[altar] = true;
		}
	}

	//the boss hint note lies on the altar
	@Override
	protected void createItems() {
		int altar = altarCell();
		if (altar != -1) {
			drop( new HintNote( BossShuffle.bossNameOfSet( BossShuffle.setOf( Dungeon.depth ) ) ), altar );
		}
	}

	public boolean hasChosen() {
		return chosen;
	}

	//to be called when the choice (hint or consumable) is confirmed
	public void confirmChoice() {
		chosen = true;
	}

	@Override
	public boolean activateTransition( Hero hero, LevelTransition transition ) {
		if (chosen && transition.type == LevelTransition.Type.REGULAR_ENTRANCE) {
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndMessage( Messages.get( hero, "no_return" ) ) );
				}
			} );
			return false;
		}
		return super.activateTransition( hero, transition );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHOSEN, chosen );
		bundle.put( SIDE_LEFT, sideLeft );
		bundle.put( CAGE_CLOSED, cageClosed );
		bundle.put( HINT_ARMED, hintArmed );
		bundle.put( COLLAPSED, collapsed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		//read first: super.restoreFromBundle builds the flag maps, which need the layout and the cage state
		chosen = bundle.getBoolean( CHOSEN );
		sideLeft = bundle.getBoolean( SIDE_LEFT );
		cageClosed = bundle.getBoolean( CAGE_CLOSED );
		hintArmed = bundle.getBoolean( HINT_ARMED );
		collapsed = bundle.getBoolean( COLLAPSED );
		super.restoreFromBundle( bundle );
	}
}
