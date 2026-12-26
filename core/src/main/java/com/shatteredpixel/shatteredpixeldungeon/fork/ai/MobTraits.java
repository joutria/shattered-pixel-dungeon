/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Pixel dungeon fork additions
 * Copyright (C) 2026 fork contributors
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

package com.shatteredpixel.shatteredpixeldungeon.fork.ai;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollTrickster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevCunning;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.Tutorial;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/**
 * Decides which enemies are "special" enough to react to the environment.
 * Regular enemies keep blundering into fire and gas, as in vanilla SPD.
 */
public class MobTraits {

	//enemies that always adapt: casters, thieves and other clever foes (subclasses included)
	private static final Class<?>[] SMART = new Class<?>[]{
			Thief.class,            //also Bandit
			GnollTrickster.class,
			GnollSapper.class,
			GnollGeomancer.class,
			Shaman.class,
			Warlock.class,
			Necromancer.class,      //also Spectral Necromancer
			Monk.class,             //also Senior
			Golem.class,
			DM200.class,            //also DM-201
			Elemental.class,
			Succubus.class,
			Smart.class             //the fork's own clever enemies
	};

	//when true, any other enemy has a small chance to be cunning and adapt too
	public static final boolean RANDOM_CUNNING = true;
	//percent chance for a regular enemy to be cunning
	public static final int CUNNING_CHANCE = 20;

	public static boolean adapts( Char ch ){
		if (!(ch instanceof Mob)) return false;
		Mob m = (Mob) ch;
		if (Char.hasProp(m, Char.Property.STATIC)
				|| Char.hasProp(m, Char.Property.IMMOVABLE)
				|| Char.hasProp(m, Char.Property.OBJECT)) {
			return false;
		}
		if (m.alignment == Char.Alignment.ALLY) return true;
		if (Char.hasProp(m, Char.Property.BOSS) || Char.hasProp(m, Char.Property.MINIBOSS)) return true;
		if (m.buff(ChampionEnemy.class) != null) return true;
		return isSmart(m) || isCunning(m);
	}

	public static boolean isSmart( Mob m ){
		for (Class<?> c : SMART){
			if (c.isInstance(m)) return true;
		}
		return false;
	}

	//cunning is derived from the actor id, so it is stable across saves without storing anything
	public static boolean isCunning( Mob m ){
		//the tutorial teaches the basics: nobody there dodges the fire or calls for help
		if (Tutorial.in()) return false;
		if (m.buff(DevCunning.class) != null) return true; //forced from the dev menu
		if (!RANDOM_CUNNING || m.alignment != Char.Alignment.ENEMY || isSmart(m)) return false;
		long hash = (m.id() * 0x9E3779B1L) & 0xFFFFFFFFL;
		return (hash >>> 8) % 100 < CUNNING_CHANCE;
	}

	//extra line for the enemy's description, or null
	public static String descriptionNote( Mob m ){
		if (isCunning(m)) return Messages.get(MobTraits.class, "cunning");
		return null;
	}
}
