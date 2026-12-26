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

package com.shatteredpixel.shatteredpixeldungeon.fork.rivals;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.relics.Relic;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.ForkQuests;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.QuestNPC;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.RewardParcel;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.RegionBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.RegionMob;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.RushLevel;
import com.shatteredpixel.shatteredpixeldungeon.fork.temple.TempleLevel;
import com.shatteredpixel.shatteredpixeldungeon.fork.temple.TempleTreasure;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.ForkPortal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Base for the four rivals, from Magic Ling Pixel Dungeon (by LingASDJ and its team), with their fights
 * rewritten for this game. Their strong moves are always announced: the cells turn red and are struck
 * on the rival's next turn.
 */
public abstract class RivalBoss extends RegionBoss {

	private int[] aimed = new int[0];
	private boolean met = false;

	//the rival that lives beside each region's boss
	public static RivalBoss of( int depth ){
		switch (depth){
			case 5:  return new CrivusFruit();
			case 15: return new DiamondKnight();
			case 20: return new DwarfGeneral();
			case 25: return new Cerberus();
			default: return null;
		}
	}

	public static boolean on(){
		return ForkSettings.on(ForkSettings.Feature.RIVAL_BOSSES);
	}

	//ForkWorld.decorate: a dark portal on the floor before each region's boss, on either path
	public static void place( Level level ){
		int boss = Dungeon.depth + 1;
		if (!on() || of(boss) == null || ForkQuests.get("rival_" + boss) > 0) return;
		if (open(level, QuestNPC.freeCell(level, level.entrance(), 6), boss)) ForkQuests.set("rival_" + boss, 1);
	}

	public static boolean open( Level level, int cell, int boss ){
		if (cell < 0) return false;
		if (level.map[cell] == Terrain.EMPTY || level.map[cell] == Terrain.GRASS || level.map[cell] == Terrain.EMBERS){
			Level.set(cell, Terrain.EMPTY_SP, level);
		}
		level.transitions.add(new LevelTransition(level, cell, LevelTransition.Type.BRANCH_EXIT,
				boss, TempleLevel.BRANCH, LevelTransition.Type.REGULAR_ENTRANCE));
		Blob.seed(cell, 1, ForkPortal.Rival.class, level);
		return true;
	}

	//--- announced blows ---

	protected void warn( java.util.Collection<Integer> cells ){
		ArrayList<Integer> good = new ArrayList<>();
		for (int c : cells) if (c != pos && Dungeon.level.insideMap(c) && !Dungeon.level.solid[c]) good.add(c);
		aimed = new int[good.size()];
		for (int i = 0; i < aimed.length; i++){
			aimed[i] = good.get(i);
			GameScene.targetedCell(aimed[i], TICK);
		}
		if (Dungeon.hero != null) Dungeon.hero.interrupt();
		spend(TICK);
	}

	//one cell of an announced blow, for each cell
	protected abstract void strike( int cell, Char ch );

	protected void struck( int[] cells ){}

	protected void hurt( Char ch, int min, int max ){
		if (ch == null || ch == this || ch.alignment == alignment || !ch.isAlive()) return;
		int dmg = Math.round(Random.NormalIntRange(min, max)*AscensionChallenge.statModifier(this)) - ch.drRoll();
		if (dmg <= 0) return;
		ch.damage(dmg, this);
		if (ch == Dungeon.hero && !ch.isAlive()){
			Dungeon.fail(this);
			GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", name())));
		}
	}

	@Override
	protected boolean act(){
		if (aimed.length > 0 && paralysed <= 0){
			int[] now = aimed;
			aimed = new int[0];
			for (int c : now) strike(c, Actor.findChar(c));
			struck(now);
			spend(TICK);
			return true;
		}
		return super.act();
	}

	@Override
	public void notice(){
		boolean first = !met;
		met = true;
		super.notice();
		if (first) firstSeen();
	}

	protected void firstSeen(){}

	protected static boolean any( Class<? extends Mob> cls ){
		return count(cls) > 0;
	}

	//a free cell for something the rival puts on the floor, away from the hero if there is room
	protected static int spot( int minFromHero ){
		int hero = Dungeon.hero == null ? -1 : Dungeon.hero.pos;
		if (Dungeon.level instanceof RushLevel) return ((RushLevel) Dungeon.level).arenaCell(hero, minFromHero);
		return QuestNPC.freeCell(Dungeon.level, hero, minFromHero);
	}

	protected static void put( Mob m, int cell ){
		if (cell < 0) return;
		m.pos = cell;
		GameScene.add(m, 1f);
		if (Dungeon.level.heroFOV[cell]) CellEmitter.get(cell).burst(SmokeParticle.FACTORY, 6);
	}

	//its helpers go with it
	protected static void clear( Class<? extends Mob> cls ){
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (cls.isInstance(m) && m.isAlive()) m.die(null);
	}

	@Override
	public void die( Object cause ){
		super.die(cause);
		yell(Messages.get(this, "defeated"));
		if (!(Dungeon.level instanceof RivalArena)) return;
		ForkQuests.set("rival_" + Dungeon.depth, 2);
		Dungeon.level.drop(new Relic().quantity(2), pos).sprite.drop();
		final ArrayList<Item> rewards = TempleTreasure.rewards();
		final String title = Messages.titleCase(name()), text = Messages.get(RegionBoss.class, "reward");
		final RivalBoss boss = this;
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				RewardParcel.offer(boss.sprite(), title, text, rewards);
			}
		});
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle(bundle);
		bundle.put("aimed", aimed);
		bundle.put("met", met);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle(bundle);
		aimed = bundle.getIntArray("aimed");
		if (aimed == null) aimed = new int[0];
		met = bundle.getBoolean("met");
	}

	/** Something a rival puts on the floor: it stands still until it is broken. */
	public static abstract class Thing extends RegionMob {
		{
			stationary = true;
			state = PASSIVE;
			EXP = 0;
			properties.add(Property.IMMOVABLE);
			properties.add(Property.INORGANIC);
		}

		@Override
		protected boolean act(){
			alerted = false;
			state = PASSIVE;
			if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) fieldOfView = new boolean[Dungeon.level.length()];
			throwItems();
			turn();
			spend(TICK);
			return true;
		}

		protected void turn(){}

		@Override
		public void beckon( int cell ){}

		@Override
		public boolean reset(){
			return true;
		}
	}
}
