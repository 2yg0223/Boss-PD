package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordImageSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

/**
 * The Sword's image: the upside-down sword stuck in the altar of the boss2 floor. It is only
 * a picture: it has no health (no health bar in its info window) and can't be hurt.
 * When the hero interacts with it, the image goes away and the real boss, the Sword, takes
 * its place. Name and description are in the messages files.
 */
public class SwordImage extends Mob {

	{
		spriteClass = SwordImageSprite.class;

		//HP can't be 0 (that would count as dead), so it is the bare minimum and is never shown
		HP = HT = 1;
		EXP = 0;
		defenseSkill = 0;

		//not an enemy: the hero interacts with it instead of attacking it
		alignment = Alignment.NEUTRAL;
		//stands still, doesn't act
		state = PASSIVE;

		//OBJECT: no health bar or buffs in the info window
		properties.add(Property.INORGANIC);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.OBJECT);
	}

	//the hero touches it: the image turns into the boss
	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) {
			return false;
		}

		int cell = pos;

		//the image goes away...
		destroy();
		if (sprite != null) {
			sprite.killAndErase();
		}

		//...and the boss takes its place
		Sword sword = new Sword();
		sword.pos = cell;
		GameScene.add( sword );
		BossHealthBar.assignBoss( sword );

		return false;
	}

	@Override
	public void beckon( int cell ) {
	}

	//can't be hurt
	@Override
	public boolean isInvulnerable( Class effect ) {
		return true;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//do nothing
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}
}
