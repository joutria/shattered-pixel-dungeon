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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.Lich;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.RunLog;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DiamondKnight;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DwarfGeneral;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.RivalBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.skills.Skills;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameSettings;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Up to v2.7.4 a boss of the rush could put what kept it from harm in the camp, where nobody looked for it, and
 * runs were lost to that. A lost run's save is gone, but its entry in the rankings still has the hero with what they
 * wore, their talents and what was in the quickslots: once per phone, that hero can go back to the fight they lost.
 */
public class Comeback {

	private static final String USED = "rush_comeback";
	private static final List<Class<?>> UNFAIR = Arrays.asList(DwarfGeneral.class, DiamondKnight.class, Lich.class);

	//set on the hero screen, used up by the next new run
	static Comeback chosen = null;

	final Rankings.Record record;
	final int stage;

	private Comeback( Rankings.Record record, int stage ){
		this.record = record;
		this.stage = stage;
	}

	/** The last run that can go back to its fight, or null. */
	public static Comeback find(){
		if (GameSettings.getBoolean(USED, false) || !RivalBoss.on()) return null;
		Rankings.INSTANCE.load();
		List<Rankings.Record> records = Rankings.INSTANCE.records;
		//the run logs know the fight, newest first
		for (String log : RunLog.runs()){
			int stage = lastStage(log);
			if (stage == 0) continue;
			for (Rankings.Record r : records){
				if (fits(r) && log.contains("| " + r.heroClass + "/") && log.contains("| lv " + r.herolevel + " hp ") && unfair(r, stage)){
					return new Comeback(r, stage);
				}
			}
		}
		//no log of it: whoever killed the hero tells which one it was
		int last = Rankings.INSTANCE.lastRecord;
		if (last < 0 || last >= records.size()) return null;
		Rankings.Record r = records.get(last);
		if (!fits(r) || r.cause == null) return null;
		Class<?> killer = r.cause.getEnclosingClass() != null ? r.cause.getEnclosingClass() : r.cause;
		if (!UNFAIR.contains(killer)) return null;
		for (int stage = 1; stage <= Rush.COUNT; stage++){
			if (Rush.newBoss(stage).getClass() == killer) return new Comeback(r, stage);
		}
		return null;
	}

	//SPD's count of floors stays at 0 in the boss rush
	private static boolean fits( Rankings.Record r ){
		return !r.win && !r.daily && r.heroClass != null && r.gameData != null && r.gameData.contains(Rankings.HERO)
				&& r.gameData.getBundle(Rankings.STATS).getInt("maxDepth") == 0;
	}

	private static boolean unfair( Rankings.Record r, int stage ){
		return UNFAIR.contains(Rush.newBoss(stage, r.gameData.getLong(Rankings.SEED)).getClass());
	}

	private static final Pattern FLOOR = Pattern.compile("(?m)^F(\\d+) \\(\\d+/" + Rush.BRANCH + "\\)");

	private static int lastStage( String log ){
		int stage = 0;
		Matcher m = FLOOR.matcher(log);
		while (m.find()) stage = Math.max(stage, Integer.parseInt(m.group(1)));
		return stage;
	}

	public String boss(){
		return Rush.newBoss(stage, record.gameData.getLong(Rankings.SEED)).name();
	}

	//from the hero screen, like its own start button
	void start(){
		chosen = this;
		Rush.picked = true;
		Workshop.picked = Workshop.NOT;
		GamesInProgress.selectedClass = record.heroClass;
		GamesInProgress.randomizedClass = false;
		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		seed();
		ActionIndicator.clearAction();
		InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
		Game.switchScene(InterlevelScene.class);
	}

	//the same camps and bosses as in the lost run
	void seed(){
		Dungeon.seed = record.gameData.getLong(Rankings.SEED);
		Dungeon.customSeedText = record.gameData.getString(Rankings.CUSTOM_SEED);
	}

	//Rush.newRun: the hero of the lost run takes the place of the new one
	void apply(){
		Hero fresh = Dungeon.hero;
		Bundle data = record.gameData;

		Actor.clear();
		//the actors of the lost run keep their numbers, so the new ones start far from them
		Bundle next = new Bundle();
		next.put("nextid", 1_000_000);
		Actor.restoreNextID(next);
		Dungeon.quickslot.reset();
		Dungeon.hero = null;
		Hero hero = (Hero) data.get(Rankings.HERO);
		if (hero == null){
			Dungeon.hero = fresh;
			return;
		}
		Dungeon.hero = hero;
		Dungeon.challenges = data.getInt(Rankings.CHALLENGES);
		Statistics.restoreFromBundle(data.getBundle(Rankings.STATS));
		Statistics.heldItemValue = 0; //counted again when this run ends
		Statistics.gameWon = false;
		Badges.loadLocal(data.getBundle(Rankings.BADGES));

		Buff.affect(hero, Regeneration.class);
		Buff.affect(hero, Hunger.class);
		hero.timeToNow();
		for (Buff b : hero.buffs()) b.timeToNow();
		hero.updateHT(false);
		hero.HP = hero.HT;
		Skills.adopt(hero);

		//the rankings don't keep the backpack: its bags, and enough to begin again
		for (Item i : fresh.belongings.backpack.items.toArray(new Item[0])){
			if ((i instanceof Bag || i instanceof Waterskin) && hero.belongings.getItem(i.getClass()) == null){
				if (i instanceof Bag) ((Bag) i).clear();
				i.collect(hero.belongings.backpack);
			}
		}
		new Food().collect(hero.belongings.backpack);
		new PotionOfHealing().quantity(3).identify(false).collect(hero.belongings.backpack);
		if (hero.subClass == HeroSubClass.NONE && Rush.depth(stage) > 10) new TengusMask().collect(hero.belongings.backpack);
		if (hero.armorAbility == null && Rush.depth(stage) > 19) new KingsCrown().collect(hero.belongings.backpack);

		Rush.beaten(stage - 1);
		Dungeon.depth = Rush.depth(stage);
		GameSettings.put(USED, true);
	}
}
