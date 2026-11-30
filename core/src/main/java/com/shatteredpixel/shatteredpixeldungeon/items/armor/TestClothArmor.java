package com.shatteredpixel.shatteredpixeldungeon.items.armor;

/**
 * Boss PD: TEMPORARY cloth armor whose defense is always exactly 5 (5-5), regardless of its
 * level, so that the knight's armor penetration can be checked with fixed numbers.
 */
public class TestClothArmor extends ClothArmor {

	private static final int DEFENSE = 5;

	@Override
	public int DRMax( int lvl ) {
		return DEFENSE;
	}

	@Override
	public int DRMin( int lvl ) {
		return DEFENSE;
	}
}
