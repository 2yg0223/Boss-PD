package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RollCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Rolling;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Sword;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

/**
 * Roll skill item (red seal).
 * Moves the hero up to 2 cells toward the chosen cell in 1 turn. Until the hero's next
 * action every attack against it misses. Has a cooldown.
 */
public class RollSkill extends Item {

	public static final String AC_USE = "USE";

	//temporary values
	private static final int DISTANCE = 2;
	private static final float COOLDOWN = 4f; //shows 3, 2, 1 after the roll turn, 0 = ready

	{
		image = ItemSpriteSheet.SEAL;

		defaultAction = AC_USE;

		unique = true;
		bones = false;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			//0 left means the cooldown is over
			RollCooldown cd = hero.buff( RollCooldown.class );
			if (cd != null && cd.cooldown() > 0) {
				GLog.w( Messages.get( this, "cooldown", (int)Math.ceil( cd.cooldown() ) ) );
				return;
			}
			if (hero.rooted) {
				PixelScene.shake( 1, 1f );
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell( roller );
		}
	}

	@Override
	public String status() {
		Hero hero = Dungeon.hero;
		if (hero != null) {
			RollCooldown cd = hero.buff( RollCooldown.class );
			//no 0 is shown: 0 means the cooldown is over
			if (cd != null && cd.cooldown() > 0) return Integer.toString( (int)Math.ceil( cd.cooldown() ) );
		}
		return null;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	private static CellSelector.Listener roller = new CellSelector.Listener() {

		@Override
		public void onSelect( Integer target ) {
			if (target == null) return;

			final Hero hero = Dungeon.hero;
			if (target == hero.pos) return;

			//walk up to DISTANCE cells along the line (fewer if the chosen cell is closer),
			// stopping before walls (the roll goes through characters, but lands on a free cell)
			Ballistica line = new Ballistica( hero.pos, target, Ballistica.WONT_STOP );
			int maxSteps = Math.min( DISTANCE, Dungeon.level.distance( hero.pos, target ) );
			int dest = hero.pos;
			int destStep = 0;
			//the Demon Swords on the way (rolling through one makes it lose the hero)
			final ArrayList<Sword> through = new ArrayList<>();
			final ArrayList<Integer> throughStep = new ArrayList<>();
			for (int i = 1; i <= maxSteps && i < line.path.size(); i++) {
				int cell = line.path.get( i );
				if (!Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) {
					break;
				}
				Char in = Actor.findChar( cell );
				if (in != null) {
					//the roll goes through anybody, but can't land on them
					if (in instanceof Sword) {
						through.add( (Sword)in );
						throughStep.add( i );
					}
					continue;
				}
				dest = cell;
				destStep = i;
			}

			if (dest == hero.pos) {
				GLog.w( Messages.get( RollSkill.class, "blocked" ) );
				return;
			}

			final int landing = dest;

			//white smoke trailing in the direction of the roll (same effect as the monk's dash)
			hero.sprite.emitter().start( Speck.factory( Speck.JET ), 0.01f,
					Math.round( 4 + 2 * Dungeon.level.trueDistance( hero.pos, landing ) ) );
			//same movement as the monk's dash: a flat, fast slide. It is only the picture:
			// the turn is spent right away (below), so the enemies start acting while the
			// hero is still sliding and the dodge looks real.
			hero.sprite.jump( hero.pos, landing, 0, 0.2f, null );

			if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
				Door.leave( hero.pos );
			}
			hero.pos = landing;
			Dungeon.level.occupyCell( hero );

			//rolling through the Demon Sword (landing behind it) makes it lose the hero
			for (int k = 0; k < through.size(); k++) {
				if (throughStep.get( k ) < destStep) {
					through.get( k ).loseHero();
				}
			}

			//attacks miss until the hero's next action
			Buff.affect( hero, Rolling.class );
			Buff.affect( hero, RollCooldown.class, COOLDOWN );
			Item.updateQuickslot();

			Invisibility.dispel();
			hero.spendAndNext( Actor.TICK );
		}

		@Override
		public String prompt() {
			return Messages.get( RollSkill.class, "prompt" );
		}
	};
}
