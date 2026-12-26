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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoDM300;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoGoo;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoKing;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoLevel;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoYog;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.Placement;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.QuestNPC;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.JarOfSouls;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.Lich;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.RegionBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.RivalBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.EelMother;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** One stage of the boss rush: a camp at the bottom, the arena above it, and the stairs down behind the boss. */
public class RushLevel extends EchoLevel {

	private static final int W = 21, H = 35, DOOR = 23;
	private boolean started = false;

	public boolean started(){
		return started;
	}

	private int at( int x, int y ){
		return x + y*W;
	}

	@Override
	protected boolean build(){
		setSize(W, H);
		transitions.clear();
		Painter.fill(this, 0, 0, W, H, Terrain.WALL);
		//the arena
		Painter.fill(this, 1, 1, W - 2, DOOR - 1, Terrain.EMPTY);
		Painter.fill(this, 2, 2, W - 4, DOOR - 3, Terrain.EMPTY_SP);
		Painter.fill(this, 3, 3, W - 6, DOOR - 5, Terrain.EMPTY);
		for (int[] p : new int[][]{{5, 6}, {W - 7, 6}, {5, 16}, {W - 7, 16}}) Painter.fill(this, p[0], p[1], 2, 2, Terrain.WALL);
		Mob boss = Rush.newBoss(Rush.stage());
		if (boss instanceof EchoGoo || boss instanceof EelMother){
			Painter.fill(this, 3, 10, 5, 5, Terrain.WATER);
			Painter.fill(this, W - 8, 10, 5, 5, Terrain.WATER);
		} else if (boss instanceof EchoDM300){
			for (int[] v : new int[][]{{4, 4}, {W - 5, 4}, {4, 20}, {W - 5, 20}}) map[at(v[0], v[1])] = Terrain.INACTIVE_TRAP;
		} else if (boss instanceof EchoKing){
			map[at(W/2, 5)] = Terrain.PEDESTAL;
		}
		//the camp
		Painter.fill(this, 3, DOOR + 1, W - 6, H - DOOR - 2, Terrain.EMPTY_SP);
		map[at(W/2, DOOR)] = Terrain.DOOR;
		map[at(4, DOOR + 2)] = Terrain.ALCHEMY;
		int well = at(W - 5, DOOR + 2);
		map[well] = Terrain.WELL;
		Blob.seed(well, 1, WaterOfHealth.class, this);

		int stage = Rush.stage();
		int in = at(W/2, H - 3), out = at(W/2, 2);
		map[in] = Terrain.ENTRANCE;
		map[out] = Terrain.EXIT;
		transitions.add(stage == 1 ? new LevelTransition(this, in, LevelTransition.Type.SURFACE)
				: new LevelTransition(this, in, LevelTransition.Type.REGULAR_ENTRANCE,
						Rush.depth(stage - 1), Rush.BRANCH, LevelTransition.Type.REGULAR_EXIT));
		transitions.add(new LevelTransition(this, out, LevelTransition.Type.REGULAR_EXIT,
				Rush.depth(stage + 1), Rush.BRANCH, LevelTransition.Type.REGULAR_ENTRANCE));
		return true;
	}

	@Override
	public int bossCell(){
		return at(W/2, 6);
	}

	//the camp, its door included: whatever a boss puts on the floor has no business there
	public static boolean inCamp( Level level, int cell ){
		return level instanceof RushLevel && cell/W >= DOOR;
	}

	//a free cell of the arena, at least minDist from awayFrom if there is one; -1 if it is full
	public int arenaCell( int awayFrom, int minDist ){
		for (int dist : new int[]{ minDist, minDist/2, 1 }){
			ArrayList<Integer> cells = new ArrayList<>();
			for (int c = 0; c < DOOR*W; c++){
				if (!passable[c] || solid[c] || avoid[c] || pit[c]) continue;
				if (awayFrom >= 0 && distance(c, awayFrom) < dist) continue;
				if (findMob(c) != null || heaps.get(c) != null || plants.get(c) != null || traps.get(c) != null) continue;
				if (!QuestNPC.onTransition(this, c) && Placement.good(this, c)) cells.add(c);
			}
			if (!cells.isEmpty()) return Random.element(cells);
		}
		return -1;
	}

	//enemies that are sent elsewhere stay in the arena; everyone else goes to the camp's stairs
	@Override
	public int randomRespawnCell( Char ch ){
		if (ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY){
			int cell = arenaCell(ch.pos, 1);
			if (cell >= 0) return cell;
		}
		return super.randomRespawnCell(ch);
	}

	//up to v2.7.4 a banner, crystal, portal or jar could stand in the camp, where nobody looks for it
	private void bringBack(){
		int hero = Dungeon.hero == null ? -1 : Dungeon.hero.pos;
		for (Mob m : mobs){
			if (!(m instanceof RivalBoss.Thing || m instanceof JarOfSouls) || !inCamp(this, m.pos)) continue;
			int cell = arenaCell(hero, 4);
			if (cell >= 0) m.pos = cell;
		}
	}

	@Override
	protected void createMobs(){}

	//laid out in rows, left and right of the way to the door
	@Override
	protected void createItems(){
		int n = 0;
		for (Item item : Rush.loot(Rush.stage())){
			int row = n/8, col = n % 8;
			drop(item, at(col < 4 ? 5 + col : 8 + col, DOOR + 4 + row*2));
			n++;
		}
	}

	//the boss shows up when the hero steps into the arena
	@Override
	public void occupyCell( Char ch ){
		super.occupyCell(ch);
		if (started || ch != Dungeon.hero || Dungeon.branch != Rush.BRANCH || ch.pos/W >= DOOR) return;
		started = true;
		Mob boss = Rush.newBoss(Rush.stage());
		boss.pos = bossCell();
		if (boss instanceof RegionBoss) ((RegionBoss) boss).setHome(boss.pos);
		boss.state = boss.HUNTING;
		boss.maxLvl = Math.max(boss.maxLvl, 200);
		GameScene.add(boss, 1f);
		if (boss instanceof EchoYog) EchoLevel.fists(boss.pos, W);
		if (boss instanceof Lich) Lich.placeJar(this);
		boss.notice();
		BossHealthBar.assignBoss(boss);
	}

	@Override
	public String tileDesc( int tile ){
		if (tile == Terrain.EXIT) return Messages.get(RushLevel.class, "exit_desc");
		return super.tileDesc(tile);
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle(bundle);
		bundle.put("started", started);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle(bundle);
		started = bundle.getBoolean("started");
		bringBack();
	}
}
