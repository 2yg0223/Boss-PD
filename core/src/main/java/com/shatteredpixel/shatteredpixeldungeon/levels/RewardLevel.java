package com.shatteredpixel.shatteredpixeldungeon.levels;

/** Second floor of a set: the reward room (temporary plain room, to be replaced by a big space). */
public class RewardLevel extends SetFloorLevel {

	@Override
	protected int roomWidth() {
		return 15;
	}

	@Override
	protected int roomHeight() {
		return 15;
	}
}
