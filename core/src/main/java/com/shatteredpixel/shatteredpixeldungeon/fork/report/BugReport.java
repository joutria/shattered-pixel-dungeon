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
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkLinks;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ForkRegions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;

import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Builds bug reports and the address of a new GitHub issue already filled in with them. Nothing is
 * ever sent from here: the player's browser opens the issue and they decide whether to publish it.
 *
 * The crash side runs while the game is dying, so every part of it has to survive missing data.
 */
public class BugReport {

	//Android's launcher sets the phone's model and Android version here
	public static String device;

	private static final String CRASH_FILE = "fork_last_crash.txt";

	//browsers and GitHub cut long addresses, and signing in to GitHub makes this one longer
	private static final int MAX_BODY = 5500;
	private static final int MAX_FRAMES = 25;

	// ---- what a report says ----

	public static String data( boolean inRun ){
		StringBuilder sb = new StringBuilder();
		line(sb, "Version", () -> Game.version + " (" + Game.versionCode + ")");
		line(sb, "Device", () -> device != null ? device
				: System.getProperty("os.name") + " " + System.getProperty("os.version"));
		line(sb, "Screen", () -> Game.width + "x" + Game.height
				+ ", scale " + SPDSettings.scale() + ", " + Messages.lang().code());
		if (inRun) {
			line(sb, "Hero", () -> Dungeon.hero.heroClass + " / " + Dungeon.hero.subClass
					+ ", level " + Dungeon.hero.lvl + ", HP " + Dungeon.hero.HP + "/" + Dungeon.hero.HT);
			line(sb, "Floor", () -> ForkRegions.displayDepth() + " (depth " + Dungeon.depth
					+ ", branch " + Dungeon.branch + ", " + Dungeon.level.getClass().getSimpleName() + ")");
			line(sb, "Seed", () -> Dungeon.seed < DungeonSeed.TOTAL_SEEDS
					? DungeonSeed.convertToCode(Dungeon.seed) : "daily");
			line(sb, "Turn", () -> (int)Statistics.duration
					+ ", challenges " + Challenges.activeChallenges());
		}
		line(sb, "Changed switches", BugReport::changedSwitches);
		if (inRun) line(sb, "Last messages", () -> "\n" + GameLog.recent());
		return clean(sb.toString().trim());
	}

	private interface Part { String get() throws Exception; }

	private static void line( StringBuilder sb, String name, Part part ){
		String value;
		try {
			value = part.get();
		} catch (Throwable t){
			value = "?";
		}
		if (value != null) sb.append(name).append(": ").append(value).append('\n');
	}

	//only the fork's switches that aren't at their default, null if there are none
	private static String changedSwitches(){
		StringBuilder sb = new StringBuilder();
		for (ForkSettings.Feature f : ForkSettings.Feature.values()){
			boolean on = ForkSettings.on(f);
			if (on != f.defaultOn) sb.append(sb.length() > 0 ? ", " : "").append(f.key).append(on ? "=on" : "=off");
		}
		return sb.length() > 0 ? sb.toString() : null;
	}

	//reports are public, so the computer user's folder never goes in them
	static String clean( String text ){
		String home = System.getProperty("user.home");
		if (home != null && home.length() > 1) text = text.replace(home, "~");
		return text;
	}

	static String shorten( String text ){
		return text.replace("com.shatteredpixel.shatteredpixeldungeon.", "")
				.replace("com.watabou.", "")
				.replace("com.badlogic.gdx.", "");
	}

	//every cause gets its own first lines, as the last one is usually the real reason
	private static String trace( Throwable error ){
		StringBuilder sb = new StringBuilder();
		int causes = 0;
		for (Throwable t = error; t != null && causes < 5; t = t.getCause(), causes++){
			if (causes > 0) sb.append("Caused by: ");
			sb.append(t).append('\n');
			StackTraceElement[] frames = t.getStackTrace();
			for (int i = 0; i < frames.length && i < MAX_FRAMES; i++){
				sb.append("  ").append(frames[i].getClassName()).append('.').append(frames[i].getMethodName())
						.append(':').append(frames[i].getLineNumber()).append('\n');
			}
			if (frames.length > MAX_FRAMES) sb.append("  ...\n");
		}
		return clean(shorten(sb.toString().trim()));
	}

	// ---- crashes ----

	/**
	 * Hook from the crash handlers: returns the report of this crash, and keeps it for
	 * the in-game report button in case the player doesn't send it now.
	 */
	public static String crashed( Throwable error ){
		String report = trace(error) + "\n\n" + data(Dungeon.hero != null);
		keepCrash(report);
		ErrorReports.crashed(error);
		return report;
	}

	//for the in-game report button, also used by the Killswitch when the game goes on without crashing
	static void keepCrash( String report ){
		try {
			String when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(new Date());
			crashFile().writeString(when + "\n" + report, false, "UTF-8");
		} catch (Throwable t){
			//the report is still shown on the crash screen
		}
	}

	private static FileHandle crashFile(){
		return FileUtils.getFileHandle(CRASH_FILE);
	}

	//date in the first line, then the report. null if there is no unsent crash
	public static String lastCrash(){
		try {
			FileHandle file = crashFile();
			return file.exists() ? file.readString("UTF-8") : null;
		} catch (Exception e){
			return null;
		}
	}

	public static void forgetCrash(){
		try {
			crashFile().delete();
		} catch (Exception e){
			//it will be offered again, nothing else depends on it
		}
	}

	//for Android's crash screen, which runs without the game
	public static void forgetCrash( File folder ){
		new File(folder, CRASH_FILE).delete();
	}

	// ---- the GitHub issue ----

	public static String crashUrl( String report ){
		//the last cause and the place where it happened, so the list of issues tells crashes apart
		String title = "", place = "";
		String[] lines = report.split("\n");
		for (int i = 0; i < lines.length && !lines[i].isEmpty(); i++){
			if (i == 0 || lines[i].startsWith("Caused by: ")){
				title = lines[i].replace("Caused by: ", "");
				place = i+1 < lines.length && lines[i+1].startsWith("  ") ? " (" + lines[i+1].trim() + ")" : "";
			}
		}
		if (title.length() > 90) title = title.substring(0, 90) + "...";
		return url(title + place, report);
	}

	public static String url( String title, String report ){
		return url(title, text("body", "**What happened?**\n\n\n**What were you doing just before?**\n\n"), report);
	}

	//the notes of a run (RunLog). Long ones are cut here, so the page asks to paste them whole
	public static String runUrl( String log ){
		return url(text("run_title", "Run log"), text("run_body", "Paste the whole log here, it is already copied:\n\n"), log);
	}

	private static String url( String title, String head, String report ){
		String body = encode(head + "\n```\n" + report + "\n```\n");
		//whole lines are dropped from the end until it fits
		while (body.length() > MAX_BODY && report.contains("\n")){
			report = report.substring(0, report.lastIndexOf('\n'));
			body = encode(head + "\n```\n" + report + "\n...\n```\n");
		}
		if (body.length() > MAX_BODY){
			body = encode(head + "\n```\n" + report.substring(0, Math.min(report.length(), 500)) + "\n...\n```\n");
		}
		return ForkLinks.NEW_ISSUE + "?title=" + encode(title) + "&body=" + body;
	}

	//game texts may not be available when a crash happens very early
	public static String text( String key, String fallback ){
		try {
			String text = Messages.get(BugReport.class, key);
			return text == null || text.equals(Messages.NO_TEXT_FOUND) ? fallback : text;
		} catch (Throwable t){
			return fallback;
		}
	}

	private static String encode( String text ){
		try {
			return URLEncoder.encode(text, "UTF-8").replace("+", "%20");
		} catch (UnsupportedEncodingException e){
			return "";
		}
	}
}
