/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ParalyticDart extends TippedDart {
	
	{
		image = ItemSpriteSheet.PARALYTIC_DART;
	}
	
	//boss pd: it does no damage when it hits, only the anesthesia
	@Override
	public int min( int lvl ) {
		return 0;
	}

	@Override
	public int max( int lvl ) {
		return 0;
	}

	//boss pd: no strength needed (so the hero never gets the penalty of a weak hero)
	@Override
	public int STRReq( int lvl ) {
		return 0;
	}

	//boss pd: only the description (no tier, strength, accuracy or durability text of a thrown weapon)
	@Override
	public String info() {
		return desc();
	}

	//boss pd: it is used up when it hits or is thrown at nothing: it leaves nothing behind (no dart that drops, no dart that
	// sticks to the target, no leftover plain dart)
	@Override
	protected void onThrow( int cell ) {
		Char enemy = Actor.findChar( cell );
		if (enemy == null || enemy == curUser) {
			parent = null;
		} else if (!curUser.shoot( enemy, this )) {
			//dodged: it is not used up, it drops there
			rangedMiss( cell );
		} else {
			parent = null;
		}
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		//when processing charged shot, only stun enemies
		if (!processingChargedShot || attacker.alignment != defender.alignment) {
			//boss pd: always 4 turns, and damage doesn't break it (see Anesthesia)
			Buff.prolong(defender, Anesthesia.class, Anesthesia.DURATION);
		}
		return super.proc( attacker, defender, damage );
	}
	
}
