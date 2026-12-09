package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwordImageSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.Cutscene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.utils.Callback;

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

		//the hero stands still during the scene (no walking animation)
		Cutscene.freezeHero();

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

		//the screen shakes
		PixelScene.shake( 4, 1.2f );

		//the sword speaks (each line on its own log line)
		GLog.newLine();
		GLog.n( Messages.get( Sword.class, "line1" ) );
		GLog.newLine();
		GLog.n( Messages.get( Sword.class, "line2" ) );
		GLog.newLine();
		GLog.n( Messages.get( Sword.class, "line3" ) );

		//and the hero is blown away from the sword, to the end of the room
		blowAway( (Char)Dungeon.hero, cell );

		//the hero spends a turn right now, so the flight starts at once. (Without this the hero
		// just waits for the next command and the flight would only start after it.)
		Dungeon.hero.spendAndNext( 1f );

		return true;
	}

	//seconds the flight takes per cell (smaller = faster)
	private static final float FLY_TIME_PER_CELL = 0.015f;

	//Pushes the char straight away from 'center' (the sword) until a wall, another char or a
	// hole is in the way. It flies at one steady speed.
	private void blowAway( Char ch, int center ) {
		if (ch.rooted || ch.properties().contains( Char.Property.IMMOVABLE )) return;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();

		//the 8 directions: the hero is next to the sword, so this is the way from it to the hero
		int dx = Integer.signum( ch.pos % w - center % w );
		int dy = Integer.signum( ch.pos / w - center / w );
		if (dx == 0 && dy == 0) return;

		int x = ch.pos % w;
		int y = ch.pos / w;
		int dest = ch.pos;
		int steps = 0;
		while (true) {
			int nx = x + dx;
			int ny = y + dy;
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) break;

			int cell = nx + ny * w;
			if (!Dungeon.level.passable[cell] || Dungeon.level.avoid[cell] || Actor.findChar( cell ) != null) {
				break;
			}
			x = nx;
			y = ny;
			dest = cell;
			steps++;
		}
		if (dest == ch.pos) return;

		//the same time per cell, so the speed is the same however far it goes
		float duration = Math.max( 0.1f, steps * FLY_TIME_PER_CELL );

		final int newPos = dest;
		final int initialPos = ch.pos;
		final Char pushed = ch;
		Actor.add( new Pushing( ch, ch.pos, newPos, duration, new Callback() {
			@Override
			public void call() {
				if (initialPos != pushed.pos || Actor.findChar( newPos ) != null) {
					//something moved it before the push finished, cancel to be safe
					pushed.sprite.place( pushed.pos );
					Camera.main.panFollow( pushed.sprite, 20f );
					return;
				}
				int oldPos = pushed.pos;
				pushed.pos = newPos;
				if (Dungeon.level.map[oldPos] == Terrain.OPEN_DOOR) {
					Door.leave( oldPos );
				}
				Dungeon.level.occupyCell( pushed );
				if (pushed == Dungeon.hero) {
					Dungeon.observe();
					GameScene.updateFog();
				}
				//the camera goes back to its normal follow
				Camera.main.panFollow( pushed.sprite, 20f );
			}
		} ).constantSpeed() );

		//while flying, the camera is locked on the hero. The normal follow (20) lags behind at
		// this speed, so it is set high enough to keep up every frame.
		if (ch == Dungeon.hero) {
			Camera.main.panFollow( ch.sprite, 120f );
		}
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
