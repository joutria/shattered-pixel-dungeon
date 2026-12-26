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

package com.shatteredpixel.shatteredpixeldungeon.fork.tutorial;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyOrders;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.Captive;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.Oil;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Gem;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Sockets;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.CombatStyle;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * One floor of the tutorial: a column of rooms, from the bottom up, with a gate between each two. The room the
 * hero is in decides what is asked; its gate opens when that is done. Whatever a room needs is given again
 * if it gets lost, so nobody can be left stuck.
 */
public class TutorialLevel extends Level {

	private static final int W = 13, MID = W/2;

	//rows of each room, from the bottom up
	private static final int[][] HEIGHTS = {
			{ 5, 5, 7, 7, 5, 7, 3 },
			{ 7, 5, 9, 5, 7, 13 }
	};

	//rooms of the first floor
	private static final int EXAMINE = 0, ARMORY = 1, FIGHT = 2, SECRET = 3, SUPPLIES = 4, BARRICADE = 5, STAIRS = 6;
	//and of the second
	private static final int STYLE = 0, GEM = 1, CAPTIVE = 2, POT = 3, OIL = 4, GUARDIAN = 5;

	private static final int SEEDS = 3;

	private int room = 0;             //the furthest one the hero has been in
	private boolean done = false;     //what it asks is done
	private boolean told = false;     //its explanation has been shown
	private boolean second = false;   //in the captive's room: freed. In the supplies': eaten
	private boolean flag = false;     //examined, ordered
	private boolean guards = false;   //the captive's jailers have come
	private int oil = 0;              //cells of oil at first
	private int kept = -1;            //the room that the retry button goes back to the start of
	private boolean whole = false;    //it has been seen from its start by a version with that button

	{
		color1 = 0x48763c;
		color2 = 0x59994a;
	}

	private int floor(){
		return Dungeon.depth;
	}

	private boolean is( int floor, int r ){
		return floor() == floor && room == r;
	}

	@Override
	public String tilesTex(){
		return floor() == 1 ? Assets.Environment.TILES_SEWERS : Assets.Environment.TILES_PRISON;
	}

	@Override
	public String waterTex(){
		return floor() == 1 ? Assets.Environment.WATER_SEWERS : Assets.Environment.WATER_PRISON;
	}

	@Override
	public void playLevelMusic(){
		if (floor() == 1) Music.INSTANCE.playTracks(SewerLevel.SEWER_TRACK_LIST, SewerLevel.SEWER_TRACK_CHANCES, false);
		else Music.INSTANCE.playTracks(PrisonLevel.PRISON_TRACK_LIST, PrisonLevel.PRISON_TRACK_CHANCES, false);
	}

	// ---- the map ----

	private int[] heights(){
		return HEIGHTS[Math.max(0, Math.min(HEIGHTS.length, floor()) - 1)];
	}

	private int at( int x, int y ){
		return x + y*W;
	}

	//first row above a room, where its gate is
	private int gateRow( int r ){
		int y = height() - 1;
		for (int i = 0; i <= r; i++) y -= heights()[i] + 1;
		return y;
	}

	private int bottom( int r ){
		return gateRow(r) + heights()[r];
	}

	private int middle( int r ){
		return gateRow(r) + (heights()[r] + 1)/2;
	}

	private int gate( int r ){
		return at(MID, gateRow(r));
	}

	private int roomOf( int cell ){
		for (int r = 0; r < heights().length; r++) if (cell/W > gateRow(r)) return r;
		return heights().length - 1;
	}

	//where the hero comes in, and where what a room gives is laid
	private int start( int r ){
		return at(MID, bottom(r));
	}

	private int gift( int r ){
		//on the hero's side of the chasm
		return at(MID, is(2, OIL) && r == OIL ? gateRow(r) + 6 : middle(r));
	}

	@Override
	protected boolean build(){
		int h = 1;
		for (int rows : heights()) h += rows + 1;
		setSize(W, h);
		Painter.fill(this, 0, 0, W, h, Terrain.WALL);
		int last = heights().length - 1;
		for (int r = 0; r <= last; r++){
			Painter.fill(this, 1, gateRow(r) + 1, W - 2, heights()[r], Terrain.EMPTY);
			if (r < last) map[gate(r)] = Terrain.CRYSTAL_DOOR;
		}

		if (floor() == 1){
			map[at(MID, gateRow(EXAMINE) + 2)] = Terrain.STATUE;
			corners(ARMORY, Terrain.PEDESTAL);
			Painter.fill(this, 1, middle(FIGHT) - 1, 2, 3, Terrain.GRASS);
			Painter.fill(this, W - 3, middle(FIGHT) - 1, 2, 3, Terrain.GRASS);
			//the key is in a closet behind a hidden door
			Painter.fill(this, 3, gateRow(SECRET) + 1, 1, heights()[SECRET], Terrain.WALL);
			map[hidden()] = Terrain.SECRET_DOOR;
			//where a search finds it: the tiles next to it, marked so the lesson can say "stand here"
			for (int y = -1; y <= 1; y++) map[hidden() + 1 + y*W] = Terrain.EMPTY_SP;
			map[gate(SECRET)] = Terrain.LOCKED_DOOR;
			corners(SUPPLIES, Terrain.BOOKSHELF);
			//water, in case the flames get to you
			Painter.fill(this, 1, middle(BARRICADE), 3, 3, Terrain.WATER);
			Painter.fill(this, W - 4, middle(BARRICADE), 3, 3, Terrain.WATER);
			map[gate(BARRICADE)] = Terrain.BARRICADE;
		} else {
			corners(STYLE, Terrain.STATUE);
			corners(GEM, Terrain.PEDESTAL);
			Painter.fill(this, 1, middle(CAPTIVE) - 1, 2, 3, Terrain.GRASS);
			map[at(MID, gateRow(POT) + 2)] = Terrain.ALCHEMY;
			chasm();
			corners(GUARDIAN, Terrain.STATUE);
			Painter.fill(this, 1, middle(GUARDIAN), 3, 4, Terrain.WATER);
		}

		int in = start(0), out = at(MID, 1);
		map[in] = Terrain.ENTRANCE;
		map[out] = Terrain.EXIT;
		transitions.add(floor() == 1 || !Dungeon.levelHasBeenGenerated(1, Tutorial.BRANCH)
				? new LevelTransition(this, in, LevelTransition.Type.SURFACE)
				: new LevelTransition(this, in, LevelTransition.Type.REGULAR_ENTRANCE,
						floor() - 1, Tutorial.BRANCH, LevelTransition.Type.REGULAR_EXIT));
		transitions.add(new LevelTransition(this, out, LevelTransition.Type.REGULAR_EXIT,
				floor() + 1, Tutorial.BRANCH, LevelTransition.Type.REGULAR_ENTRANCE));
		return true;
	}

	//between the hero and the rats on the oil. A bridge crosses it once the oil has burned
	private void chasm(){
		Painter.fill(this, 1, gateRow(OIL) + 4, W - 2, 2, Terrain.CHASM);
	}

	private void bridge(){
		boolean laid = false;
		for (int y = 4; y <= 5; y++){
			int cell = at(MID, gateRow(OIL) + y);
			if (map[cell] != Terrain.CHASM) continue;
			set(cell, Terrain.EMPTY_SP);
			GameScene.updateMap(cell);
			laid = true;
		}
		if (!laid) return;
		Dungeon.observe();
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p(text("bridge"));
	}

	//nobody can fall into the chasm (Tutorial.noJump), and what falls short lands on the hero's side instead of being lost
	@Override
	public Heap drop( Item item, int cell ){
		return super.drop(item, map[cell] == Terrain.CHASM ? free(at(cell % W, gateRow(OIL) + 6)) : cell);
	}

	private void corners( int r, int terrain ){
		int up = gateRow(r) + 1, down = bottom(r);
		for (int y : new int[]{ up, down }) for (int x : new int[]{ 1, W - 2 }) map[at(x, y)] = terrain;
	}

	@Override
	protected void createMobs(){
		if (floor() == 1){
			sleeper(new Rat(), at(MID + 3, gateRow(FIGHT) + 2));
			sleeper(new Rat(), at(MID - 3, gateRow(FIGHT) + 2));
			return;
		}
		if (CombatStyle.on()){
			Dummy dummy = new Dummy();
			dummy.pos = at(MID, middle(STYLE));
			mobs.add(dummy);
		}
		Mob captive = new Gnoll();
		captive.pos = at(MID, middle(CAPTIVE));
		Captive.shackle(captive);
		mobs.add(captive);
		for (int x = -1; x <= 1; x++) sleeper(new Sleeper(), at(MID + 2*x, gateRow(OIL) + 2));
		Guardian guardian = new Guardian();
		sleeper(guardian, at(MID, gateRow(GUARDIAN) + 3));
	}

	//the rats on the oil: only fire or a blow wakes them up, so there is all the time in the world to aim
	public static class Sleeper extends Rat {

		@Override
		protected boolean act(){
			if (state == SLEEPING && buff(Burning.class) == null){
				enemySeen = false;
				spend(TICK);
				return true;
			}
			return super.act();
		}

		@Override
		public void beckon( int cell ){
			if (state != SLEEPING) super.beckon(cell);
		}
	}

	private void sleeper( Mob m, int cell ){
		m.pos = cell;
		m.state = m.SLEEPING;
		mobs.add(m);
	}

	@Override
	protected void createItems(){
		if (floor() == 1){
			drop(new WornShortsword().identify(), at(MID - 2, middle(ARMORY)));
			ClothArmor armor = new ClothArmor();
			armor.identify();
			armor.affixSeal(new BrokenSeal());
			drop(armor, at(MID + 2, middle(ARMORY)));
			drop(new ScrollOfUpgrade().identify(), gift(ARMORY));
			drop(new IronKey(floor()), at(1, middle(SECRET)));
			drop(new SmallRation(), at(MID - 2, middle(SUPPLIES)));
			drop(new PotionOfHealing().identify(), at(MID + 2, middle(SUPPLIES)));
			drop(new PotionOfLiquidFlame(), gift(BARRICADE));
			return;
		}
		if (Gem.on()) drop(Gem.make(Gem.Kind.RUBY), gift(GEM));
		drop(seeds(SEEDS), gift(POT));
		drop(new PotionOfLiquidFlame().identify(), start(OIL) - W);
		drop(new PotionOfLiquidFlame().identify(), start(GUARDIAN) - W);
		if (ForkSettings.on(ForkSettings.Feature.ELEMENT_COMBOS)){
			for (int y = 1; y <= 3; y++) for (int x = MID - 3; x <= MID + 3; x++) pour(at(x, gateRow(OIL) + y));
			pourGuardianOil();
		}
	}

	private void pourGuardianOil(){
		if (!ForkSettings.on(ForkSettings.Feature.ELEMENT_COMBOS)) return;
		Blob there = blobs.get(Oil.class);
		for (int y = 0; y < 3; y++) for (int x = MID - 1; x <= MID + 1; x++){
			int cell = at(x, middle(GUARDIAN) - 2 + y);
			if (there == null || there.cur == null || there.cur[cell] == 0) pour(cell);
		}
	}

	//floors made before there was a chasm, if the hero hasn't got there yet
	private void addChasm(){
		chasm();
		buildFlagMaps();
		for (Mob m : mobs.toArray(new Mob[0])) if (roomOf(m.pos) == OIL && m.state == m.SLEEPING && !(m instanceof Sleeper)){
			mobs.remove(m);
			sleeper(new Sleeper(), m.pos);
		}
	}

	private static Item seeds( int n ){
		return new Sungrass.Seed().identify().quantity(n);
	}

	private void pour( int cell ){
		Blob.seed(cell, 1, Oil.class, this);
		if (roomOf(cell) == OIL) oil++;
	}

	private int oilLeft(){
		Blob b = blobs.get(Oil.class);
		if (b == null || b.volume == 0) return 0;
		int n = 0;
		for (int y = gateRow(OIL) + 1; y <= bottom(OIL); y++) for (int x = 1; x < W - 1; x++) if (b.cur[at(x, y)] > 0) n++;
		return n;
	}

	@Override
	public Mob createMob(){
		return null;
	}

	@Override
	public Actor addRespawner(){
		return null;
	}

	@Override
	public int randomRespawnCell( Char ch ){
		return free(start(room));
	}

	// ---- the lessons ----

	//RetryButton: a room is kept as soon as the hero can act in it
	boolean toKeep(){
		return told && whole && kept != room;
	}

	void keep(){
		kept = room;
	}

	boolean isKept(){
		return whole && kept == room;
	}

	//RetryButton: this floor made again, with the hero at the start of the same room and the ones before it done
	void remake(){
		Hero hero = Dungeon.hero;
		Actor.fixTime();
		Dungeon.level = null; //as in Dungeon.newLevel
		Actor.clear();
		TutorialLevel fresh = new TutorialLevel();
		fresh.create();
		fresh.room = room;
		for (int r = 0; r < room; r++) fresh.map[gate(r)] = map[gate(r)] == Terrain.OPEN_DOOR ? Terrain.DOOR : map[gate(r)];
		fresh.buildFlagMaps();
		for (Heap h : fresh.heaps.valueList()) if (roomOf(h.pos) < room) fresh.heaps.remove(h.pos);
		for (Mob m : fresh.mobs.toArray(new Mob[0])) if (roomOf(m.pos) < room) fresh.mobs.remove(m);

		hero.pos = start(room);
		hero.HP = hero.HT;
		PotionOfHealing.cure(hero);
		Buff.detach(hero, Burning.class);
		Hunger hunger = hero.buff(Hunger.class);
		if (hunger != null && hunger.isStarving()) hunger.satisfy(Hunger.HUNGRY);
		//whoever was freed comes along, but not to the room where that is done
		if (!is(2, CAPTIVE)){
			int side = -1;
			for (Mob m : mobs) if (m.isAlive() && m.alignment == Char.Alignment.ALLY){
				m.pos = hero.pos + side;
				fresh.mobs.add(m);
				side = side < 0 ? -side : -side - 1;
				if (side < -4) break;
			}
		}
		//what the room asks for is still to be done
		if (is(1, ARMORY)){
			hero.belongings.weapon = null;
			hero.belongings.armor = null;
			Statistics.upgradesUsed = 0;
		} else if (is(1, SUPPLIES)) Statistics.foodEaten = 0;
		else if (is(2, POT)) Statistics.itemsCrafted = 0;
		Dungeon.level = fresh;
	}

	boolean complete(){
		return done && room == heights().length - 1;
	}

	//of the room's texts and pictures
	String key( String part ){
		return "f" + floor() + "r" + room + (is(2, CAPTIVE) && second ? "b" : "") + part;
	}

	private static String text( String key ){
		return Messages.get(Tutorial.class, key);
	}

	String title(){
		return text("f" + floor() + "r" + room);
	}

	String explanation(){
		return text(key("_text"));
	}

	//what the banner asks for
	String goal(){
		if (!done) return text(key("_goal"));
		return text(room == heights().length - 1 ? "goal_exit" : "goal_go_on");
	}

	void begin(){
		if (told) return;
		told = whole = true;
		Hero hero = Dungeon.hero;
		if (is(1, FIGHT)){
			//one of them has heard you
			for (Mob m : mobs) if (m instanceof Rat){
				m.aggro(hero);
				break;
			}
		} else if (is(1, SUPPLIES)){
			hero.HP = Math.min(hero.HP, hero.HT/2);
			Hunger hunger = Buff.affect(hero, Hunger.class);
			if (hunger.hunger() < Hunger.HUNGRY) hunger.affectHunger(hunger.hunger() - Hunger.HUNGRY - 1);
		} else if (is(2, STYLE)){
			Buff.detach(hero, CombatStyle.class);
			if (hero.lvl < 2) hero.earnExp(hero.maxExp() - hero.exp, Tutorial.class);
		} else if (is(2, GUARDIAN)){
			for (Mob m : mobs) if (m instanceof Guardian){
				m.aggro(hero);
				m.notice();
				BossHealthBar.assignBoss(m);
			}
		}
		Tutorial.tell(key(""), title(), explanation());
	}

	@Override
	public void occupyCell( Char ch ){
		super.occupyCell(ch);
		if (ch != Dungeon.hero || !Tutorial.in()) return;
		int now = roomOf(ch.pos);
		//not from the gate itself, so that the way in is free
		if (now <= room || ch.pos/W == gateRow(now - 1)) return;
		room = now;
		done = told = second = flag = false;
		begin();
	}

	void examined( int cell ){
		if (is(1, EXAMINE) && map[cell] == Terrain.STATUE) flag = true;
		//reading takes no turn, so don't wait for one
		check();
	}

	//the hidden door of the key's closet, in the left wall of its room
	int hidden(){
		return at(3, middle(SECRET));
	}

	//a search that found nothing: in the key's room, say where it would
	void searchedNothing(){
		if (is(1, SECRET) && map[hidden()] == Terrain.SECRET_DOOR) GLog.w(text("search_closer"));
	}

	void ordered(){
		if (is(2, CAPTIVE) && second) flag = true;
	}

	//every turn
	void check(){
		if (done || !told) return;
		if (is(2, CAPTIVE)) captive();
		if (is(2, OIL) && (enemies().isEmpty() || oilLeft() <= oil/2 && !burning())) bridge();
		if (finished()) finish();
		else restock();
	}

	private boolean finished(){
		Hero hero = Dungeon.hero;
		if (floor() == 1) switch (room){
			case EXAMINE:   return flag;
			case ARMORY:    return hero.belongings.weapon() != null && hero.belongings.armor() != null && Statistics.upgradesUsed > 0;
			case FIGHT:     return enemies().isEmpty();
			case SECRET:    return map[gate(SECRET)] != Terrain.LOCKED_DOOR;
			case SUPPLIES:  return Statistics.foodEaten > 0 && count(PotionOfHealing.class) == 0;
			case BARRICADE: return map[gate(BARRICADE)] != Terrain.BARRICADE;
			case STAIRS:    return true;
		}
		switch (room){
			case STYLE:     return !CombatStyle.on() || CombatStyle.cooldown(hero) > 0;
			case GEM:       return !Gem.on() || socketed();
			case CAPTIVE:   return guards && enemies().isEmpty();
			case POT:       return Statistics.itemsCrafted > 0;
			//however they died: one that wakes up may walk out of the oil
			case OIL:       return enemies().isEmpty();
			case GUARDIAN:  return enemies().isEmpty();
		}
		return false;
	}

	private void finish(){
		done = true;
		if (is(2, STYLE)){
			for (Mob m : mobs.toArray(new Mob[0])) if (m instanceof Dummy) m.die(null);
		}
		if (room == heights().length - 1){
			if (floor() == Tutorial.FLOORS){
				Badges.validateTutorial();
				GLog.p(text("complete"));
			}
			return;
		}
		int gate = gate(room);
		if (map[gate] == Terrain.CRYSTAL_DOOR){
			set(gate, Terrain.DOOR);
			GameScene.updateMap(gate);
			Dungeon.observe();
			Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
			GLog.p(text("open"));
		}
	}

	//freed, given an order, and only then do its jailers come
	private void captive(){
		if (guards) return;
		Mob chained = null, friend = null;
		for (Mob m : mobs){
			if (m.buff(Captive.Shackles.class) != null) chained = m;
			else if (m instanceof Gnoll && m.alignment == Char.Alignment.ALLY) friend = m;
		}
		if (chained != null) return;
		if (!second && friend != null && AllyOrders.on()){
			second = true;
			friend.HP = friend.HT;
			Tutorial.tell(key(""), title(), explanation());
			return;
		}
		//without a friend to command (nothing should kill it, but still) the fight is on
		if (second && !flag && friend != null) return;
		second = guards = true;
		for (int x : new int[]{ MID - 2, MID + 2 }){
			Mob m = new Gnoll();
			m.pos = free(at(x, gateRow(CAPTIVE) + 1));
			GameScene.add(m, 1f);
			m.aggro(Dungeon.hero);
		}
		GLog.w(text("guards"));
	}

	//whatever is still needed and is nowhere to be found
	private void restock(){
		if (floor() == 1){
			if (room == ARMORY && Statistics.upgradesUsed == 0) give(new ScrollOfUpgrade().identify(), 1);
			if (room == SECRET && Notes.keyCount(new IronKey(floor())) == 0) give(new IronKey(floor()), 1);
			if (room == SUPPLIES && Statistics.foodEaten == 0) give(new SmallRation(), 1);
			if (room == BARRICADE && !burning()) give(new PotionOfLiquidFlame(), 1);
		} else {
			if (room == GEM) give(Gem.make(Gem.Kind.RUBY), 1);
			if (room == POT) give(seeds(1), SEEDS);
			if (room == OIL && oilLeft() > oil/2 && !burning()) give(new PotionOfLiquidFlame().identify(), 1);
		}
	}

	private boolean burning(){
		Blob fire = blobs.get(Fire.class);
		return fire != null && fire.volume > 0;
	}

	private void give( Item item, int needed ){
		int missing = needed - count(item.getClass());
		if (missing <= 0) return;
		Heap heap = drop(item.quantity(missing), free(gift(room)));
		if (heap.sprite != null) heap.sprite.drop();
		GLog.i(text("again"), item.name());
	}

	//in the backpack or on the floor, up to this room: what waits in the next ones can't be reached yet
	private int count( Class<? extends Item> cls ){
		int n = 0;
		for (Item i : Dungeon.hero.belongings) if (cls.isInstance(i)) n += i.quantity();
		for (Heap h : heaps.valueList()) if (roomOf(h.pos) <= room) for (Item i : h.items) if (cls.isInstance(i)) n += i.quantity();
		return n;
	}

	private boolean socketed(){
		for (Item i : Dungeon.hero.belongings) if (i instanceof EquipableItem && Sockets.used(i) > 0) return true;
		for (Heap h : heaps.valueList()) for (Item i : h.items) if (i instanceof EquipableItem && Sockets.used(i) > 0) return true;
		return false;
	}

	//anything hostile up to this room, as a chase may go back down
	private ArrayList<Mob> enemies(){
		ArrayList<Mob> list = new ArrayList<>();
		for (Mob m : mobs){
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && roomOf(m.pos) <= room) list.add(m);
		}
		return list;
	}

	//the closest cell to this one, in the same room, where someone fits
	private int free( int cell ){
		return free(cell, null);
	}

	private int free( int cell, Char who ){
		int best = cell, r = roomOf(cell);
		float dist = Float.MAX_VALUE;
		for (int y = gateRow(r) + 1; y <= bottom(r); y++) for (int x = 1; x < W - 1; x++){
			int c = at(x, y);
			if (!passable[c] || map[c] == Terrain.DOOR || map[c] == Terrain.EXIT) continue;
			if (Actor.findChar(c) != null && Actor.findChar(c) != who) continue;
			if (r == SECRET && floor() == 1 && x < 4) continue; //the closet
			float d = trueDistance(cell, c);
			if (d < dist){
				dist = d;
				best = c;
			}
		}
		return best;
	}

	//Tutorial.saved: the hero back at the way in, the enemies back at the far side and unhurt
	void restartRoom(){
		for (Mob m : enemies()){
			m.HP = m.HT;
			if (!(m instanceof Dummy)) ScrollOfTeleportation.appear(m, free(at(m.pos % W, gateRow(room) + 2), m));
		}
		ScrollOfTeleportation.appear(Dungeon.hero, free(start(room), Dungeon.hero));
		if (is(2, GUARDIAN)){
			//what helps against it is there again for each attempt
			pourGuardianOil();
			give(new PotionOfLiquidFlame().identify(), 1);
			give(new PotionOfHealing().identify(), 1);
		}
		Dungeon.observe();
		GameScene.updateFog();
	}

	// ---- names ----

	@Override
	public String tileName( int tile ){
		if (tile == Terrain.CRYSTAL_DOOR) return text("gate_name");
		if (tile == Terrain.STATUE && floor() == 1) return text("statue_name");
		return super.tileName(tile);
	}

	@Override
	public String tileDesc( int tile ){
		if (tile == Terrain.CRYSTAL_DOOR) return text("gate_desc");
		if (tile == Terrain.CHASM) return text("chasm_desc");
		if (tile == Terrain.STATUE && floor() == 1) return text("statue_desc");
		return super.tileDesc(tile);
	}

	// ---- saving ----

	private static final String ROOM = "room", DONE = "done", TOLD = "told", SECOND = "second", FLAG = "flag", GUARDS = "guards", OIL_AT_FIRST = "oil", KEPT = "kept", WHOLE = "whole";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle(bundle);
		bundle.put(ROOM, room);
		bundle.put(DONE, done);
		bundle.put(TOLD, told);
		bundle.put(SECOND, second);
		bundle.put(FLAG, flag);
		bundle.put(GUARDS, guards);
		bundle.put(OIL_AT_FIRST, oil);
		bundle.put(KEPT, kept);
		bundle.put(WHOLE, whole);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle(bundle);
		room = bundle.getInt(ROOM);
		done = bundle.getBoolean(DONE);
		told = bundle.getBoolean(TOLD);
		second = bundle.getBoolean(SECOND);
		flag = bundle.getBoolean(FLAG);
		guards = bundle.getBoolean(GUARDS);
		oil = bundle.getInt(OIL_AT_FIRST);
		kept = bundle.contains(KEPT) ? bundle.getInt(KEPT) : -1;
		whole = bundle.getBoolean(WHOLE);
		if (floor() == 2 && room < OIL && map[at(MID, gateRow(OIL) + 4)] != Terrain.CHASM) addChasm();
		//made before v2.7.11: the key's room had no floor to stand on for the search
		if (floor() == 1) for (int y = -1; y <= 1; y++) if (map[hidden() + 1 + y*W] == Terrain.EMPTY) map[hidden() + 1 + y*W] = Terrain.EMPTY_SP;
	}
}
