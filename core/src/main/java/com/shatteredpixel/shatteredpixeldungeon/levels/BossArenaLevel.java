package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Rect;

/**
 * Shared map of the boss floors (boss1 ~ boss5): Tengu's phase-2 room, an elliptical
 * arena (same shape as in PrisonBossLevel) with a 3x8 corridor below it for the way in and a
 * 3x8 corridor above it for the way down. No mobs. Each boss floor is a small subclass that only picks its tiles and colors.
 *
 * (Levels are re-created by class name when a game is loaded, so they need a
 * no-argument constructor. That's why this isn't one class with parameters.)
 */
public abstract class BossArenaLevel extends Level {

	{
		//the player should be able to see the whole arena
		viewDistance = 12;
	}

	private static final int W = 32;
	private static final int H = 32;

	//the way in and the way down are in corridors 3 wide and 8 long, joined to the arena
	private static final int CORRIDOR_W = 3;
	private static final int CORRIDOR_H = 8;

	//same size and shape as Tengu's arena in PrisonBossLevel (15x15), moved down so that the
	// upper corridor fits above it
	private static final Rect arena = new Rect(3, 8, 18, 23);

	@Override
	protected boolean build() {

		setSize(W, H);

		Painter.fill(this, 0, 0, W, H, Terrain.WALL);
		Painter.fill(this, arena, Terrain.WALL);
		Painter.fillEllipse(this, arena, 1, Terrain.EMPTY);

		//find the top-most and bottom-most floor cells in the middle column of the arena
		int cx = arena.left + arena.width() / 2;
		int yTop = -1, yBottom = -1;
		for (int y = arena.top; y <= arena.bottom; y++) {
			if (map[cx + y * W] == Terrain.EMPTY) {
				if (yTop == -1) yTop = y;
				yBottom = y;
			}
		}
		if (yTop == -1) return false;

		int entrance, exit;
		if (hasCorridors()) {
			//the corridors: one below the arena (the way in), one above it (the way down)
			Painter.fill(this, cx - CORRIDOR_W / 2, yBottom + 1, CORRIDOR_W, CORRIDOR_H, Terrain.EMPTY);
			Painter.fill(this, cx - CORRIDOR_W / 2, yTop - CORRIDOR_H, CORRIDOR_W, CORRIDOR_H, Terrain.EMPTY);

			//a wall with a door in the middle between the arena and each corridor
			if (sealedArena()) {
				int rowIn = yBottom + 1;
				int rowOut = yTop - 1;
				for (int x = cx - CORRIDOR_W / 2; x <= cx + CORRIDOR_W / 2; x++) {
					map[x + rowIn * W] = Terrain.WALL;
					map[x + rowOut * W] = Terrain.WALL;
				}
				map[cx + rowIn * W] = Terrain.DOOR;
				map[cx + rowOut * W] = Terrain.DOOR;
			}

			//the way in: 2nd row from the bottom of the lower corridor, middle column
			entrance = cx + (yBottom + CORRIDOR_H - 1) * W;

			//the way down: the same, turned upside down (2nd row from the top of the upper corridor)
			exit = cx + (yTop - CORRIDOR_H + 1) * W;
		} else {
			//no corridors: the stairs sit in the wall, right against the arena's bottom and top
			entrance = cx + (yBottom + 1) * W;
			exit = cx + (yTop - 1) * W;
		}

		transitions.add(new LevelTransition(this, entrance, LevelTransition.Type.REGULAR_ENTRANCE));
		map[entrance] = Terrain.ENTRANCE;

		transitions.add(new LevelTransition(this, exit, LevelTransition.Type.REGULAR_EXIT));
		map[exit] = Terrain.EXIT;

		return true;
	}

	//false: no corridors above and below the arena, the stairs are in the wall right at its
	// edge. A floor can override this.
	protected boolean hasCorridors() {
		return true;
	}

	//true: a wall with a door separates the arena from each corridor (the doors get locked
	// when the fight starts, see lockDoors). A floor can override this.
	protected boolean sealedArena() {
		return false;
	}

	//the two doors of a sealed arena (below and above it), found again from the map
	private int[] doorCells() {
		int cx = arena.left + arena.width() / 2;
		int yTop = -1, yBottom = -1;
		//only the rows of the ellipse itself (the corridor below is floor too, and would be
		// taken for the arena's bottom)
		for (int y = arena.top; y <= arena.bottom - 2; y++) {
			if (map[cx + y * W] == Terrain.EMPTY) {
				if (yTop == -1) yTop = y;
				yBottom = y;
			}
		}
		if (yTop == -1) return new int[0];
		return new int[]{ cx + (yBottom + 1) * W, cx + (yTop - 1) * W };
	}

	private void setDoors( int terrain, int from ) {
		if (!hasCorridors() || !sealedArena()) return;
		for (int cell : doorCells()) {
			if (map[cell] != from && !(from == Terrain.DOOR && map[cell] == Terrain.OPEN_DOOR)) continue;
			//never close a door on somebody
			if (Actor.findChar( cell ) != null) continue;
			set( cell, terrain );
			GameScene.updateMap( cell );
		}
		Dungeon.observe();
	}

	//the fight starts: both doors are locked
	public void lockDoors() {
		setDoors( Terrain.LOCKED_DOOR, Terrain.DOOR );
	}

	//the fight is over: both doors can be used again
	public void unlockDoors() {
		setDoors( Terrain.DOOR, Terrain.LOCKED_DOOR );
	}

	//true if the cell is inside the round room itself (not in the corridors above and below it).
	// The corridors are at the rows right above and below the ellipse, so rows are enough.
	public boolean inArena( int cell ) {
		int y = cell / width();
		return y >= arena.top + 1 && y <= arena.bottom - 2;
	}

	//the middle of the arena
	protected int arenaCenterCell() {
		return (arena.left + arena.width() / 2) + (arena.top + arena.height() / 2) * W;
	}

	@Override
	public Mob createMob() {
		return null;
	}

	@Override
	protected void createMobs() {
	}

	public Actor addRespawner() {
		return null;
	}

	@Override
	protected void createItems() {
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		return entrance() - width();
	}
}
