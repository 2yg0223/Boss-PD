package com.shatteredpixel.shatteredpixeldungeon.levels;

/** Second floor of a set: the reward room (plain 13x5 rectangle, width x height; temporary). */
public class RewardLevel extends SetFloorLevel {

	@Override
	protected int roomWidth() {
		return 13;
	}

	@Override
	protected int roomHeight() {
		return 5;
	}
}
