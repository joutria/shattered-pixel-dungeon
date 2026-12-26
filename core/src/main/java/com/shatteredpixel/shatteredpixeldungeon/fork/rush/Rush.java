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

package com.shatteredpixel.shatteredpixeldungeon.fork.rush;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoDM300;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoGoo;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoKing;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoTengu;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoYog;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.ForkQuests;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.RewardParcel;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.IceGuardian;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.Lich;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.PrimalGolem;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.RegionBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.SpiderQueen;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.YogsHeart;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.Cerberus;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.CrivusFruit;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DiamondKnight;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DwarfGeneral;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.RivalBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.temple.TempleTreasure;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.EelMother;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.FrostGuardian;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.MagmaColossus;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.PlagueDoctor;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.ShadowLord;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/**
 * The boss rush: a separate way to play, picked on the hero screen. No dungeon, just the bosses one after
 * another, from the sewers' to the Yog of old, each behind a camp with healing water, an alchemy pot and
 * loot. After the last one they come back stronger, for as long as you can stand (branch 9).
 * A stage's depth is what its loot and its boss are worth, so everything scales as usual.
 */
public class Rush {

	public static final int BRANCH = 9;
	private static final String KEY = "boss_rush";

	//set on the hero screen, used up by the next new run
	public static boolean picked = false;

	private static final Object[][] STAGES = {
			{ EchoGoo.class, 3 }, { EelMother.class, 4 }, { CrivusFruit.class, 5 },
			{ SpiderQueen.class, 7 }, { EchoTengu.class, 9 }, { PlagueDoctor.class, 10 },
			{ PrimalGolem.class, 12 }, { EchoDM300.class, 13 }, { MagmaColossus.class, 14 }, { DiamondKnight.class, 15 },
			{ IceGuardian.class, 17 }, { EchoKing.class, 18 }, { FrostGuardian.class, 19 }, { DwarfGeneral.class, 20 },
			{ Lich.class, 22 }, { ShadowLord.class, 23 }, { Cerberus.class, 24 }, { EchoYog.class, 25 }, { YogsHeart.class, 26 }
	};

	public static final int COUNT = STAGES.length;

	public static boolean in(){
		return Dungeon.branch == BRANCH;
	}

	//Dungeon.init, once the hero is ready
	public static void newRun(){
		if (picked && !Dungeon.daily && RivalBoss.on()){
			ForkQuests.set(KEY, 1);
			Dungeon.depth = depth(1);
			Dungeon.branch = BRANCH;
			if (Comeback.chosen != null) Comeback.chosen.apply();
		}
		picked = false;
		Comeback.chosen = null;
	}

	//stages count from 1 and never end
	public static int depth( int stage ){
		return stage <= COUNT ? (Integer) STAGES[stage - 1][1] : depth(COUNT) + stage - COUNT;
	}

	public static int stage( int depth ){
		for (int i = 1; i <= COUNT; i++) if (depth(i) >= depth) return i;
		return COUNT + depth - depth(COUNT);
	}

	public static int stage(){
		return stage(Dungeon.depth);
	}

	//which boss a stage has: the list first, then any of them, never the same twice in a row
	static int bossOf( int stage ){
		return bossOf(stage, Dungeon.seed);
	}

	private static int bossOf( int stage, long seed ){
		if (stage <= COUNT) return stage - 1;
		return (int)(((seed % 1000 + 1000) % 1000 + stage*7L) % COUNT);
	}

	static Mob newBoss( int stage ){
		return newBoss(stage, Dungeon.seed);
	}

	@SuppressWarnings("unchecked")
	static Mob newBoss( int stage, long seed ){
		return Reflection.newInstance((Class<? extends Mob>) STAGES[bossOf(stage, seed)][0]);
	}

	//AscensionChallenge.statModifier: past the list, every boss grows from its own depth up to the stage's
	public static float mult( Char ch ){
		if (!in() || !(ch instanceof Mob) || ch.alignment != Char.Alignment.ENEMY) return 1f;
		int stage = stage();
		if (stage <= COUNT) return 1f;
		int own = (Integer) STAGES[bossOf(stage)][1];
		return (Dungeon.depth + 5 + 2*(stage - COUNT))/(own + 5f);
	}

	//Extras.floorEntered: the experience the floors in between would have given
	static void prepare( Hero hero ){
		int want = Dungeon.depth + 2;
		for (int i = 0; i < 40 && hero.lvl < want && hero.isAlive(); i++){
			hero.earnExp(Math.max(1, hero.maxExp() - hero.exp), Rush.class);
		}
	}

	public static void floorEntered(){
		if (!in() || Dungeon.hero == null) return;
		prepare(Dungeon.hero);
		int s = stage();
		if (s == 1) GLog.p(Messages.get(Rush.class, "welcome"));
		GLog.w(Messages.get(Rush.class, "stage", s, Messages.titleCase(newBoss(s).name())));
	}

	private static boolean boss( Mob m ){
		return m.isAlive() && m.alignment == Char.Alignment.ENEMY && big(m);
	}

	private static boolean big( Mob m ){
		return Char.hasProp(m, Char.Property.BOSS) || Char.hasProp(m, Char.Property.MINIBOSS);
	}

	static boolean bossesLeft(){
		for (Mob m : Dungeon.level.mobs) if (boss(m)) return true;
		return false;
	}

	//Extras.mobDied
	public static void mobDied( final Mob mob ){
		if (!(Dungeon.level instanceof RushLevel) || !big(mob)) return;
		for (Mob m : Dungeon.level.mobs) if (m != mob && boss(m)) return;
		//nothing it called up outlives it
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (m != mob && m.isAlive() && m.alignment == Char.Alignment.ENEMY) m.die(null);
		}
		int stage = stage();
		beaten(stage);
		GLog.p(Messages.get(Rush.class, stage == COUNT ? "all_done" : "cleared"));
		final ArrayList<Item> rewards = TempleTreasure.rewards();
		final String title = Messages.titleCase(mob.name()), text = Messages.get(RegionBoss.class, "reward");
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				RewardParcel.offer(mob.sprite(), title, text, rewards);
			}
		});
	}

	static void beaten( int stage ){
		ForkQuests.set("rush_beaten", Math.max(stage, ForkQuests.get("rush_beaten")));
	}

	//ForkWorld.closed
	public static boolean shut( LevelTransition t ){
		//a hero who came back to a lost fight has no camps above to plunder again
		if (Dungeon.level instanceof RushLevel && t.type == LevelTransition.Type.REGULAR_ENTRANCE
				&& !Dungeon.levelHasBeenGenerated(t.destDepth, t.destBranch)){
			GLog.w(Messages.get(Rush.class, "no_way_up"));
			return true;
		}
		if (!(Dungeon.level instanceof RushLevel) || t.type != LevelTransition.Type.REGULAR_EXIT) return false;
		if (((RushLevel) Dungeon.level).started() && !bossesLeft()) return false;
		GLog.w(Messages.get(Rush.class, "shut"));
		return true;
	}

	//what waits in the camp before a stage
	static ArrayList<Item> loot( int stage ){
		int to = Math.min(depth(stage), 200), from = stage == 1 ? 0 : depth(stage - 1);
		int region = Math.min(4, (to - 1)/5), before = stage == 1 ? -1 : Math.min(4, (from - 1)/5);
		ArrayList<Item> loot = new ArrayList<>();
		int upgrades = Math.max(1, to*7/10 - from*7/10), strength = to*2/5 - from*2/5;
		loot.add(new ScrollOfUpgrade().quantity(upgrades));
		if (strength > 0) loot.add(new PotionOfStrength().quantity(strength));
		loot.add(new PotionOfHealing().quantity(1 + (to - from)/3));
		loot.add(stage % 2 == 1 ? new Food() : Generator.random(Generator.Category.SEED));
		for (int i = 0; i < 2; i++){
			loot.add(Generator.randomUsingDefaults(Generator.Category.POTION));
			loot.add(Generator.randomUsingDefaults(Generator.Category.SCROLL));
		}
		loot.add(Generator.randomUsingDefaults(Generator.Category.STONE));
		loot.add(new EnergyCrystal().quantity(4 + to/2));
		if (region != before || stage > COUNT && stage % 4 == 0){
			loot.add(gear(Generator.randomWeapon(region + 1)));
			loot.add(gear(Generator.randomArmor(region + 1)));
			loot.add(gear(Generator.randomMissile(region + 1)));
		}
		if (stage == 1){
			loot.add(gear(Generator.random(Generator.Category.WAND)));
			loot.add(gear(Generator.random(Generator.Category.RING)));
			loot.add(new TrinketCatalyst());
		}
		if (region == 4) loot.add(new Torch());
		//what Tengu and the King would have left behind
		if (stage > 1 && depth(stage - 1) == 9) loot.add(new TengusMask());
		if (stage > 1 && depth(stage - 1) == 18) loot.add(new KingsCrown());
		return loot;
	}

	private static Item gear( Item i ){
		if (i instanceof Weapon && ((Weapon) i).hasCurseEnchant()) ((Weapon) i).enchant(null);
		if (i instanceof Armor && ((Armor) i).hasCurseGlyph()) ((Armor) i).inscribe(null);
		i.cursed = false;
		i.cursedKnown = true;
		return i.identify(false);
	}
}
