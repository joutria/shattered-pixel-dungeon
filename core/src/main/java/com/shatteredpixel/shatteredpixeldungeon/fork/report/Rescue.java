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

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkHooks;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Scene;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.util.ArrayList;

/**
 * The two copies of a run that the Killswitch stopped, in the folder of a slot no hero uses:
 * - good/: the run's last normal save (its run file and the floor it was on), copied as it was when the game stopped.
 * - the run file and floor written at the moment it stopped, from a state that may be broken, so it goes apart and is
 *   only used if the player picks it. It is read back after writing, and dropped if it can't be.
 * Only those two files change between both copies: the other floors are saved when the hero leaves them.
 *
 * The title screen asks which one to continue from. If the moment stops the game again on the same floor, the normal save is
 * still there to go back to. Both go once the hero saves on another floor, or the run is over.
 */
public class Rescue {

	//GamesInProgress only looks at slots 1 to MAX_SLOTS
	static final int SLOT = 99;
	private static final String INFO = "rescue.dat";
	private static final String GOOD = "good";

	private static final String FROM = "slot", DEPTH = "depth", BRANCH = "branch", KIND = "kind", WHEN = "when",
			MOMENT = "moment", RESTORED = "restored", HERO = "hero", FLOOR = "floor";

	private static String folder(){
		return GamesInProgress.gameFolder(SLOT);
	}

	private static String name( String path ){
		return path.substring(path.lastIndexOf('/') + 1);
	}

	private static boolean copy( String from, String to ){
		FileHandle src = FileUtils.getFileHandle(from);
		if (src == null || !src.exists() || src.length() <= 1) return false;
		src.copyTo(FileUtils.getFileHandle(to));
		return true;
	}

	static Bundle info(){
		try {
			return FileUtils.fileExists(folder() + "/" + INFO) ? FileUtils.bundleFromFile(folder() + "/" + INFO) : null;
		} catch (Exception e){
			return null;
		}
	}

	/** Killswitch, once the game has stopped: keeps the last normal save and the moment it stopped. */
	static void write( Killswitch.Kind kind ){
		try {
			if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return;
			int slot = GamesInProgress.curSlot;
			if (slot <= 0 || slot == SLOT) return;
			int depth = Dungeon.depth, branch = Dungeon.branch;
			String floorFile = name(GamesInProgress.depthFile(slot, depth, branch));

			Bundle old = info();
			boolean again = old != null && old.getInt(FROM) == slot && old.getInt(DEPTH) == depth && old.getInt(BRANCH) == branch;
			if (!again){
				FileUtils.deleteDir(folder());
				copy(GamesInProgress.gameFile(slot), folder() + "/" + GOOD + "/" + name(GamesInProgress.gameFile(slot)));
				copy(GamesInProgress.depthFile(slot, depth, branch), folder() + "/" + GOOD + "/" + floorFile);
			}

			boolean moment = false;
			try {
				Dungeon.saveGame(SLOT);
				Dungeon.saveLevel(SLOT);
				FileUtils.bundleFromFile(GamesInProgress.gameFile(SLOT));
				FileUtils.bundleFromFile(GamesInProgress.depthFile(SLOT, depth, branch));
				moment = true;
			} catch (Throwable t){
				FileUtils.deleteFile(GamesInProgress.gameFile(SLOT));
				FileUtils.deleteFile(GamesInProgress.depthFile(SLOT, depth, branch));
			}

			Bundle info = new Bundle();
			info.put(FROM, slot);
			info.put(DEPTH, depth);
			info.put(BRANCH, branch);
			info.put(KIND, kind.name());
			info.put(WHEN, System.currentTimeMillis());
			info.put(MOMENT, moment);
			info.put(RESTORED, false);
			info.put(HERO, Dungeon.hero.heroClass.name());
			try {
				info.put(FLOOR, ForkHooks.displayDepth());
			} catch (Throwable t){
				info.put(FLOOR, depth);
			}
			FileUtils.bundleToFile(folder() + "/" + INFO, info);
		} catch (Throwable t){
			//the last normal save is untouched either way: nothing saves over it after a stop
		}
	}

	private static boolean has( Bundle info, boolean moment ){
		int slot = info.getInt(FROM), depth = info.getInt(DEPTH), branch = info.getInt(BRANCH);
		String dir = moment ? folder() : folder() + "/" + GOOD;
		return FileUtils.fileLength(dir + "/" + name(GamesInProgress.gameFile(slot))) > 1
				&& FileUtils.fileLength(dir + "/" + name(GamesInProgress.depthFile(slot, depth, branch))) > 1;
	}

	/** The rescue that still waits for the player's choice, or null. */
	static Bundle pending(){
		Bundle info = info();
		return info == null || info.getBoolean(RESTORED) ? null : info;
	}

	/** Puts one of the two copies in the run's slot. */
	static boolean restore( boolean moment ){
		Bundle info = info();
		if (info == null || !has(info, moment)) return false;
		int slot = info.getInt(FROM), depth = info.getInt(DEPTH), branch = info.getInt(BRANCH);
		String dir = moment ? folder() : folder() + "/" + GOOD;
		try {
			copy(dir + "/" + name(GamesInProgress.gameFile(slot)), GamesInProgress.gameFile(slot));
			copy(dir + "/" + name(GamesInProgress.depthFile(slot, depth, branch)), GamesInProgress.depthFile(slot, depth, branch));
			GamesInProgress.setUnknown(slot);
			if (moment){
				//the normal save stays, in case the moment stops the game again on this floor
				info.put(RESTORED, true);
				FileUtils.bundleToFile(folder() + "/" + INFO, info);
			} else {
				forget();
			}
			return true;
		} catch (Exception e){
			return false;
		}
	}

	static void forget(){
		FileUtils.deleteDir(folder());
	}

	//Dungeon.saveAll: a normal save on another floor means the run went on
	public static void saved(){
		Bundle info = info();
		if (info != null && info.getInt(FROM) == GamesInProgress.curSlot
				&& (info.getInt(DEPTH) != Dungeon.depth || info.getInt(BRANCH) != Dungeon.branch)){
			forget();
		}
	}

	//Dungeon.deleteGame: the run is over or its slot is taken by a new one
	public static void gameDeleted( int slot ){
		Bundle info = info();
		if (info != null && info.getInt(FROM) == slot) forget();
	}

	// ---- the question at the title ----

	static boolean atTitle( final Scene title ){
		final Bundle info = pending();
		if (info == null) return false;
		final boolean moment = has(info, true), good = has(info, false);
		if (!moment && !good){
			forget();
			return false;
		}

		String hero;
		try {
			hero = HeroClass.valueOf(info.getString(HERO)).title();
		} catch (Exception e){
			hero = info.getString(HERO);
		}
		Killswitch.Kind kind;
		try {
			kind = Killswitch.Kind.valueOf(info.getString(KIND));
		} catch (Exception e){
			kind = Killswitch.Kind.STUCK_TURN;
		}
		String text = Messages.get(Rescue.class, "what", hero, info.getInt(FLOOR),
				Messages.get(Rescue.class, "why_" + kind.name().toLowerCase(java.util.Locale.ENGLISH)));
		final ArrayList<Boolean> choices = new ArrayList<>();
		ArrayList<String> labels = new ArrayList<>();
		if (moment){
			text += "\n\n" + Messages.get(Rescue.class, "moment_info");
			choices.add(true);
			labels.add(Messages.get(Rescue.class, "moment"));
		}
		if (good){
			text += "\n\n" + Messages.get(Rescue.class, "good_info");
			choices.add(false);
			labels.add(Messages.get(Rescue.class, "good"));
		}
		title.add(new WndOptions(Icons.get(Icons.WARNING), Messages.get(Rescue.class, "title"), text,
				labels.toArray(new String[0])){
			@Override
			protected void onSelect( int index ){
				restore(choices.get(index));
				if (!ErrorReports.atTitle(title)) RunLogSender.atTitle(title);
			}
			@Override
			public void onBackPressed(){
				//the run can't be played until this is answered
			}
		});
		return true;
	}
}
