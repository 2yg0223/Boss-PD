package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CubeSprite;

/**
 * The Cube: boss of the boss2 floor.
 * PLACEHOLDER for now: only the body is made (no patterns yet), stats are temporary.
 *
 * The body is 3x3 cells, numbered 1-9 from the left, row by row, and 'pos' is the centre (5):
 *   1 2 3
 *   4 5 6
 *   7 8 9
 * Cells 2, 4, 5, 6, 8 (the + shape) are the foresight talisman part, cells 1, 3, 7, 9 are
 * throwing stones. The hitbox is all 9 cells: anything that hits one of them hits the Cube.
 */
public class Cube extends Mob {

	{
		spriteClass = CubeSprite.class;

		HP = HT = 100;
		EXP = 0;
		defenseSkill = 0;

		properties.add(Property.BOSS);
		properties.add(Property.IMMOVABLE);

		//stands still for now
		state = PASSIVE;
	}

	//the 8 cells around the centre
	@Override
	public int[] bodyCells() {
		if (Dungeon.level == null) return null;
		int w = Dungeon.level.width();
		return new int[]{
				pos - w - 1, pos - w, pos - w + 1,
				pos - 1,              pos + 1,
				pos + w - 1, pos + w, pos + w + 1 };
	}

	//true if the whole 3x3 body fits around 'centre': inside the map, walkable and empty
	public static boolean canStandAt( Level level, int centre ) {
		int w = level.width();
		int cx = centre % w, cy = centre / w;
		if (cx < 1 || cy < 1 || cx > w - 2 || cy > level.height() - 2) return false;

		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int c = centre + dx + dy * w;
				if (!level.passable[c] || level.solid[c] || level.avoid[c] || level.pit[c]
						|| Actor.findChar( c ) != null) {
					return false;
				}
			}
		}
		return true;
	}
}
