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

package com.shatteredpixel.shatteredpixeldungeon.fork.report;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyOrders;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Gem;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Sockets;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ForkRegions;
import com.shatteredpixel.shatteredpixeldungeon.fork.farewell.Farewell;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.Rush;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.Tutorial;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Notes of a run, floor by floor, to balance the game with: how strong the hero arrived, what hurt them, what
 * healed them and who did the killing. It is saved with the run, and the last finished runs are kept in a file.
 * Nothing in it tells who is playing: no names, device, seed or dates. The format is in docs/fork/BALANCE.md.
 *
 * Everything here is called in the middle of fights, so it only adds numbers up; texts are made when asked for.
 */
public class RunLog {

	public static final String FILE = "fork_run_logs.dat"; //also in the local backup (ForkBackup)
	private static final int KEEP_RUNS = 10;
	private static final int TOP = 5; //sources named on each line, the rest are added up

	public static class Floor implements Bundlable {
		int shown, depth, branch, lvl, ht, upgrades;
		float turns;
		int kills, allyKills;
		int low = 100; //lowest health, in %
		final LinkedHashMap<String, Integer> lost = new LinkedHashMap<>();
		final LinkedHashMap<String, Integer> healed = new LinkedHashMap<>();

		@Override
		public void storeInBundle( Bundle b ){
			b.put("n", new int[]{ shown, depth, branch, lvl, ht, upgrades, kills, allyKills, low });
			b.put("turns", turns);
			put(b, "lost", lost);
			put(b, "healed", healed);
		}

		@Override
		public void restoreFromBundle( Bundle b ){
			int[] n = b.getIntArray("n");
			shown = n[0]; depth = n[1]; branch = n[2]; lvl = n[3]; ht = n[4]; upgrades = n[5];
			kills = n[6]; allyKills = n[7]; low = n[8];
			turns = b.getFloat("turns");
			get(b, "lost", lost);
			get(b, "healed", healed);
		}
	}

	private static void put( Bundle b, String key, Map<String, Integer> map ){
		int[] vals = new int[map.size()];
		int i = 0;
		for (int v : map.values()) vals[i++] = v;
		b.put(key, map.keySet().toArray(new String[0]));
		b.put(key + "_n", vals);
	}

	private static void get( Bundle b, String key, Map<String, Integer> map ){
		String[] keys = b.getStringArray(key);
		int[] vals = b.getIntArray(key + "_n");
		if (keys == null || vals == null) return;
		for (int i = 0; i < keys.length && i < vals.length; i++) map.put(keys[i], vals[i]);
	}

	//by branch and depth, in the order they were first visited
	private static final LinkedHashMap<Integer, Floor> floors = new LinkedHashMap<>();
	private static Floor now = null;
	private static float since = 0;   //Statistics.duration when turns were last added up
	private static int lastHP = -1;   //health after the last thing noted, to notice healing from anywhere else
	private static int beforeHP = -1;
	private static boolean dev = false;
	//errors the game caught while this run was played: how many, when the last one was, and the first few kinds
	private static final ArrayList<String> errors = new ArrayList<>();
	private static int errorCount = 0;
	private static float lastError = -1;

	private static boolean on(){
		return ForkSettings.on(ForkSettings.Feature.RUN_LOG);
	}

	// ---- while playing ----

	//ForkQuests.reset, a new run or another saved one
	public static void reset(){
		floors.clear();
		now = null;
		since = 0;
		lastHP = beforeHP = -1;
		dev = false;
		synchronized (errors){
			errors.clear();
			errorCount = 0;
			lastError = -1;
		}
	}

	//ShatteredPixelDungeon.logException, from any thread
	public static void errorReported( Throwable t ){
		if (Dungeon.hero == null) return;
		String what = signature(t);
		synchronized (errors){
			errorCount++;
			lastError = Statistics.duration;
			if (errors.size() < 5 && !errors.contains(what)) errors.add(what);
		}
	}

	//the deepest cause and the first place in the game's code
	static String signature( Throwable t ){
		Throwable root = t;
		for (int i = 0; i < 5 && root.getCause() != null; i++) root = root.getCause();
		if (t instanceof Killswitch.Stopped) return "killswitch " + ((Killswitch.Stopped) t).kind;
		String at = "";
		for (StackTraceElement f : root.getStackTrace()){
			if (f.getClassName().startsWith("com.shatteredpixel")){
				at = " at " + f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber();
				break;
			}
		}
		return root.getClass().getSimpleName() + at;
	}

	//every time the hero sets foot on a floor, also when a saved run is loaded
	public static void levelSwitched(){
		if (!on() || Dungeon.hero == null) return;
		countTurns();
		int key = Dungeon.branch * 1000 + Dungeon.depth;
		now = floors.get(key);
		if (now == null){
			now = new Floor();
			now.shown = ForkRegions.displayDepth();
			now.depth = Dungeon.depth;
			now.branch = Dungeon.branch;
			now.lvl = Dungeon.hero.lvl;
			now.ht = Dungeon.hero.HT;
			now.upgrades = Statistics.upgradesUsed;
			floors.put(key, now);
		}
		if (ForkSettings.devMenu()) dev = true;
		if (lastHP < 0) lastHP = Dungeon.hero.HP;
	}

	private static void countTurns(){
		if (now != null && Statistics.duration > since) now.turns += Statistics.duration - since;
		since = Statistics.duration;
	}

	private static void add( Map<String, Integer> map, String source, int amount ){
		Integer had = map.get(source);
		map.put(source, had == null ? amount : had + amount);
	}

	//health gained since the last note by something without a name of its own here
	private static void unnamedHealing( Hero hero ){
		if (lastHP >= 0 && hero.HP > lastHP) add(now.healed, "other", hero.HP - lastHP);
		lastHP = hero.HP;
	}

	//right after a known source healed the hero
	public static void healed( Char ch, String source, int amount ){
		if (now == null || amount <= 0 || !(ch instanceof Hero) || !on()) return;
		int before = ch.HP - amount;
		if (lastHP >= 0 && before > lastHP) add(now.healed, "other", before - lastHP);
		add(now.healed, source, amount);
		lastHP = ch.HP;
	}

	public static void beforeDamage( Hero hero ){
		if (now == null || !on()) return;
		unnamedHealing(hero);
		beforeHP = hero.HP;
	}

	public static void damaged( Hero hero, Object src ){
		if (now == null || beforeHP < 0 || !on()) return;
		int hp = Math.max(0, hero.HP);
		if (beforeHP > hp) add(now.lost, name(src), beforeHP - hp);
		beforeHP = -1;
		lastHP = hp;
		if (hero.HT > 0) now.low = Math.min(now.low, 100 * hp / hero.HT);
	}

	public static void mobDied( Mob mob, Object cause ){
		if (now == null || mob.alignment != Char.Alignment.ENEMY || !on()) return;
		now.kills++;
		if (cause instanceof Mob && ((Mob) cause).alignment == Char.Alignment.ALLY) now.allyKills++;
	}

	private static String name( Object src ){
		if (src == null) return "?";
		Class<?> c = src instanceof Class ? (Class<?>) src : src.getClass();
		while (c.isAnonymousClass() && c.getSuperclass() != null) c = c.getSuperclass();
		return c.getSimpleName();
	}

	// ---- saved with the run ----

	private static final String NODE = "fork_run_log";

	public static void store( Bundle quests ){
		if (floors.isEmpty()) return;
		countTurns();
		Bundle b = new Bundle();
		b.put("floors", (Collection<Floor>) new ArrayList<>(floors.values()));
		b.put("dev", dev);
		b.put("since", since);
		synchronized (errors){
			b.put("errors", errors.toArray(new String[0]));
			b.put("error_count", errorCount);
			b.put("last_error", lastError);
		}
		quests.put(NODE, b);
	}

	public static void restore( Bundle quests ){
		if (quests == null || !quests.contains(NODE)) return;
		Bundle b = quests.getBundle(NODE);
		for (Bundlable f : b.getCollection("floors")){
			if (f instanceof Floor) floors.put(((Floor) f).branch * 1000 + ((Floor) f).depth, (Floor) f);
		}
		dev = b.getBoolean("dev");
		since = b.getFloat("since");
		synchronized (errors){
			String[] e = b.getStringArray("errors");
			if (e != null) java.util.Collections.addAll(errors, e);
			errorCount = b.getInt("error_count");
			lastError = b.contains("last_error") ? b.getFloat("last_error") : -1;
		}
	}

	// ---- as text ----

	public static boolean any(){
		return !floors.isEmpty() && Dungeon.hero != null;
	}

	//the run being played
	public static String text(){
		return any() ? text("playing") : "";
	}

	private static String text( String end ){
		countTurns();
		Hero hero = Dungeon.hero;
		StringBuilder sb = new StringBuilder();
		sb.append("CPD-LOG 1 | v").append(Game.version).append(" (").append(Game.versionCode).append(") | ")
				.append(hero.heroClass).append('/').append(hero.subClass)
				.append(" | ").append(end)
				.append(" | lv ").append(hero.lvl).append(" hp ").append(hero.HT).append(" str ").append(hero.STR())
				.append(" | upgrades ").append(Statistics.upgradesUsed)
				.append(" | ankhs ").append(Statistics.ankhsUsed)
				.append(" | challenges ").append(Challenges.activeChallenges());
		if (dev) sb.append(" | dev menu");
		if (floors.values().iterator().next().shown > 1) sb.append(" | log started late");
		ending(sb, !end.equals("playing"), end);
		sb.append("\ngear: ");
		String sep = "";
		for (Item i : new Item[]{ hero.belongings.weapon, hero.belongings.armor, hero.belongings.artifact,
				hero.belongings.misc, hero.belongings.ring }){
			if (i == null) continue;
			sb.append(sep).append(gear(i));
			sep = ", ";
		}
		sb.append("\nallies: ");
		sep = "";
		if (Dungeon.level != null) for (Mob m : AllyOrders.allies()){
			sb.append(sep).append(name(m));
			sep = ", ";
		}
		for (Floor f : floors.values()){
			sb.append("\nF").append(f.shown).append(" (").append(f.depth).append('/').append(f.branch).append(") lv ")
					.append(f.lvl).append(" hp ").append(f.ht).append(" up ").append(f.upgrades)
					.append(" turns ").append(Math.round(f.turns))
					.append(" kills ").append(f.kills);
			if (f.allyKills > 0) sb.append(" (allies ").append(f.allyKills).append(')');
			sb.append(" low ").append(f.low).append('%');
			top(sb, " | lost ", f.lost);
			top(sb, " | healed ", f.healed);
		}
		return sb.toString();
	}

	// ---- how it ended: where, against whom, and what looks wrong ----

	private interface Part { String get() throws Exception; }

	private static String safe( Part part ){
		try {
			String s = part.get();
			return s == null ? "-" : s;
		} catch (Throwable t){
			return "?";
		}
	}

	private static void ending( StringBuilder sb, boolean over, String end ){
		final Hero hero = Dungeon.hero;
		final Level level = Dungeon.level;
		ArrayList<String> flags = new ArrayList<>();
		sb.append(over ? "\nended: F" : "\nnow: F").append(safe(() -> "" + ForkRegions.displayDepth()))
				.append(" (").append(Dungeon.depth).append('/').append(Dungeon.branch)
				.append(level == null ? "" : " " + level.getClass().getSimpleName()).append(')')
				.append(" | mode ").append(safe(RunLog::mode))
				.append(" | turns on floor ").append(now == null ? 0 : Math.round(now.turns));
		if (end.endsWith(" ?")) flags.add("unknown killer");

		//bosses still standing, and enemies the hero could never walk to
		StringBuilder bosses = new StringBuilder(), away = new StringBuilder();
		try {
			boolean[] reach = reach(level, hero.pos);
			for (Mob m : level.mobs.toArray(new Mob[0])){
				if (!m.isAlive()) continue;
				boolean boss = Char.hasProp(m, Char.Property.BOSS) || Char.hasProp(m, Char.Property.MINIBOSS);
				if (boss){
					bosses.append(bosses.length() > 0 ? ", " : "").append(name(m)).append(' ').append(m.HP).append('/').append(m.HT);
					if (m.HP >= m.HT && now != null && now.turns > 100) flags.add(name(m) + " never hurt");
				}
				if (m.alignment == Char.Alignment.ENEMY && !m.flying && m.pos >= 0 && m.pos < reach.length && !reach[m.pos]){
					if (away.length() < 200) away.append(away.length() > 0 ? ", " : "").append(name(m));
					if (boss) flags.add(name(m) + " out of reach");
				}
			}
		} catch (Throwable t){
			bosses.append('?');
		}
		if (bosses.length() > 0) sb.append(" | bosses ").append(bosses);
		if (away.length() > 0){
			sb.append(" | out of reach: ").append(away);
			flags.add("enemies out of reach");
		}

		synchronized (errors){
			if (errorCount > 0){
				sb.append("\nerrors: ").append(errorCount).append(": ").append(String.join("; ", errors));
				if (lastError >= 0 && Statistics.duration - lastError < 50) flags.add("error in the last 50 turns");
			}
		}
		if (!flags.isEmpty()) sb.append("\nsuspicious: ").append(String.join(", ", flags));
		if (over) sb.append("\nlast: ").append(safe(RunLog::lastMessages));
	}

	private static String mode(){
		if (Dungeon.daily) return "daily";
		if (Rush.in()) return "boss rush";
		if (Tutorial.in()) return "tutorial";
		if (Workshop.in()) return "workshop";
		if (Farewell.in()) return "farewell";
		return "normal";
	}

	//cells the hero can walk to or open a way to, without the shared PathFinder, which the turns may be using
	private static boolean[] reach( Level level, int from ){
		int w = level.width(), len = level.length();
		boolean[] seen = new boolean[len];
		if (from < 0 || from >= len) return seen;
		int[] queue = new int[len];
		int head = 0, tail = 0;
		queue[tail++] = from;
		seen[from] = true;
		while (head < tail){
			int c = queue[head++];
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++){
				int x = c % w + dx, y = c / w + dy;
				if (x < 0 || y < 0 || x >= w || (dx == 0 && dy == 0)) continue;
				int n = y * w + x;
				if (n >= len || seen[n]) continue;
				seen[n] = true;
				if (level.passable[n] || level.avoid[n] || opens(level.map[n])) queue[tail++] = n;
			}
		}
		return seen;
	}

	//what a player can open, unlock, find or burn: a vault behind one is no bug
	private static boolean opens( int terrain ){
		return terrain == Terrain.LOCKED_DOOR || terrain == Terrain.HERO_LKD_DR || terrain == Terrain.CRYSTAL_DOOR
				|| terrain == Terrain.SECRET_DOOR || terrain == Terrain.BARRICADE || terrain == Terrain.LOCKED_EXIT;
	}

	//the last lines of the game's log, which say what happened in the last turns
	private static String lastMessages(){
		String[] lines = GameLog.recent().split("\n");
		ArrayList<String> out = new ArrayList<>();
		for (int i = lines.length - 1; i >= 0 && out.size() < 6; i--){
			String l = lines[i].trim();
			if (l.isEmpty()) continue;
			out.add(0, l.length() > 90 ? l.substring(0, 90) + "..." : l);
		}
		return String.join(" / ", out);
	}

	private static String gear( Item item ){
		StringBuilder sb = new StringBuilder(name(item)).append(item.level() < 0 ? "" : "+").append(item.level());
		List<Sockets.Slot> gems = Sockets.gems(item);
		if (!gems.isEmpty() && Gem.on()){
			String sep = " [";
			for (Sockets.Slot s : gems){
				sb.append(sep).append(s.kind.name().toLowerCase(java.util.Locale.ENGLISH)).append(' ').append(s.grade);
				sep = ", ";
			}
			sb.append(']');
		}
		return sb.toString();
	}

	private static void top( StringBuilder sb, String title, Map<String, Integer> map ){
		if (map.isEmpty()) return;
		ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>(map.entrySet());
		java.util.Collections.sort(list, (a, b) -> b.getValue() - a.getValue());
		int total = 0, rest = 0;
		for (int i = 0; i < list.size(); i++){
			total += list.get(i).getValue();
			if (i >= TOP) rest += list.get(i).getValue();
		}
		sb.append(title).append(total).append(':');
		for (int i = 0; i < list.size() && i < TOP; i++){
			sb.append(i == 0 ? " " : ", ").append(list.get(i).getKey()).append(' ').append(list.get(i).getValue());
		}
		if (rest > 0) sb.append(", more ").append(rest);
	}

	// ---- finished runs ----

	//Dungeon.fail and Dungeon.win. A run can end twice (the Amulet, then the surface): the last one stays
	public static void finished( boolean win, Object cause ){
		if (!on() || !any()) return;
		try {
			keep(text(win ? "won" : "killed by " + name(cause)));
			RunLogSender.send(); //never while holding this class' lock: send() takes its own first, then this one
		} catch (Throwable t){
			//a run must end well even if its notes can't be written
			Game.reportException(t);
		}
	}

	//The file is also read and written from the network thread, when a run arrives: whoever changes it reads and
	//saves in one go under this lock, or a run could be lost or sent twice
	private static synchronized void keep( String text ) throws java.io.IOException {
		ArrayList<String> runs = runs(), sent = sent();
		runs.add(0, text);
		while (runs.size() > KEEP_RUNS) runs.remove(runs.size() - 1);
		save(runs, sent);
	}

	//texts, newest first
	public static synchronized ArrayList<String> runs(){
		return read("runs");
	}

	//hashes of the ones already sent
	private static ArrayList<String> sent(){
		return read("sent");
	}

	private static ArrayList<String> read( String key ){
		ArrayList<String> list = new ArrayList<>();
		try {
			if (!FileUtils.fileExists(FILE)) return list;
			String[] saved = FileUtils.bundleFromFile(FILE).getStringArray(key);
			if (saved != null) java.util.Collections.addAll(list, saved);
		} catch (Exception e){
			//unreadable: start again
		}
		return list;
	}

	private static void save( ArrayList<String> runs, ArrayList<String> sent ) throws java.io.IOException {
		ArrayList<String> known = new ArrayList<>();
		for (String r : runs) if (sent.contains(id(r))) known.add(id(r));
		Bundle b = new Bundle();
		b.put("runs", runs.toArray(new String[0]));
		b.put("sent", known.toArray(new String[0]));
		FileUtils.bundleToFile(FILE, b);
	}

	private static String id( String run ){
		return Integer.toHexString(run.hashCode());
	}

	static synchronized ArrayList<String> unsent(){
		ArrayList<String> list = new ArrayList<>(), sent = sent();
		for (String r : runs()) if (!sent.contains(id(r))) list.add(r);
		return list;
	}

	static synchronized void markSent( String run ){
		try {
			ArrayList<String> sent = sent();
			sent.add(id(run));
			save(runs(), sent);
		} catch (Exception e){
			Game.reportException(e);
		}
	}
}
