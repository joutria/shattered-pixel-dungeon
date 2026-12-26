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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * The reports of what the Killswitch stopped, kept on the device and sent to the game's database for the owner to read,
 * only if the player agrees. They are asked apart from the run logs, as a report says more: where in the code it
 * stopped, the version, the phone's model and Android version (or the computer's system), the screen, the hero, floor,
 * seed and turn, the switches changed and the last lines of the game's log. Never a name, an account or a place.
 *
 * Each report goes in through one of GATES gates of its own (r0 to r4), each open once an hour, like the run logs.
 */
public class ErrorReports {

	static final int MAX_LENGTH = 8000; //as in the rules
	private static final int GATES = 5; //also as in the rules
	private static final int TRIES = 3;
	//the newest are kept while they wait to be sent
	private static final int KEEP = 10;
	private static final int FRAMES = 25;

	private static final String FOLDER = "fork_errors";
	private static final String ASKED = "fork_errors_asked";
	private static final String ALLOWED = "fork_errors_send";

	private static volatile boolean sending = false;
	private static int added = 0;

	public static boolean available(){
		return Firebase.configured();
	}

	public static boolean allowed(){
		return GameSettings.getBoolean(ALLOWED, false);
	}

	public static void allow( boolean value ){
		GameSettings.put(ASKED, true);
		GameSettings.put(ALLOWED, value);
		if (value) send();
		else forgetAll();
	}

	// ---- what a report says ----

	static String report( Killswitch.Kind kind, Throwable error ){
		return report(kind, trace(error));
	}

	private static String report( Killswitch.Kind kind, String what ){
		String head = "CPD-ERR 1 | v" + Game.version + " (" + Game.versionCode + ") | " + kind;
		String data;
		try {
			data = BugReport.data(Dungeon.hero != null);
		} catch (Throwable t){
			data = "?";
		}
		String text = head + "\n" + what + "\n\n" + data;
		return text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text;
	}

	// ---- the other errors players see ----

	//what was caught this session: an error that repeats every frame is one report
	private static final java.util.HashSet<String> caughtSeen = new java.util.HashSet<>();

	//ShatteredPixelDungeon.logException: an error the game caught and went on (often a window that did nothing)
	public static void caught( Throwable error ){
		if (error instanceof Killswitch.Stopped) return; //the Killswitch writes its own
		try {
			String what = trace(error);
			synchronized (caughtSeen){
				if (!caughtSeen.add(sameAs("\n" + what)) || caughtSeen.size() > 50) return;
			}
			add(report(Killswitch.Kind.CAUGHT, what));
		} catch (Throwable t){
			//never report the reporting: that could go round forever
		}
	}

	//BugReport.crashed: the crash screen, on Android and computers
	static void crashed( Throwable error ){
		try {
			add(report(Killswitch.Kind.CRASH, error));
		} catch (Throwable t){
			//the crash screen still shows it
		}
	}

	//WndError: an error message shown to the player, like a save that can't be loaded
	public static void shown( String message ){
		try {
			add(report(Killswitch.Kind.SHOWN, "shown: " + BugReport.clean(String.valueOf(message))));
		} catch (Throwable t){
			//the window still shows it
		}
	}

	//an overflow repeats the same few calls a thousand times: they are written once, with how often they repeat
	static String trace( Throwable error ){
		StringBuilder sb = new StringBuilder();
		int causes = 0;
		for (Throwable t = error; t != null && causes < 5; t = t.getCause(), causes++){
			if (causes > 0) sb.append("Caused by: ");
			sb.append(t).append('\n');
			StackTraceElement[] frames = t.getStackTrace();
			int period = period(frames);
			int i = 0;
			if (period > 0){
				int repeats = 1;
				while ((repeats + 1) * period <= frames.length && same(frames, 0, repeats * period, period)) repeats++;
				for (; i < period; i++) frame(sb, frames[i]);
				sb.append("  ... these ").append(period).append(" repeat ").append(repeats).append(" times\n");
				i = repeats * period;
			}
			int shown = 0;
			for (; i < frames.length && shown < FRAMES; i++, shown++) frame(sb, frames[i]);
			if (i < frames.length) sb.append("  ...\n");
		}
		return BugReport.clean(BugReport.shorten(sb.toString().trim()));
	}

	private static void frame( StringBuilder sb, StackTraceElement f ){
		sb.append("  ").append(f.getClassName()).append('.').append(f.getMethodName())
				.append(':').append(f.getLineNumber()).append('\n');
	}

	//the shortest run of calls that repeats at least 3 times from the top, or 0
	private static int period( StackTraceElement[] frames ){
		for (int p = 1; p <= 30 && 3 * p <= frames.length; p++){
			if (same(frames, 0, p, p) && same(frames, 0, 2 * p, p)) return p;
		}
		return 0;
	}

	private static boolean same( StackTraceElement[] frames, int a, int b, int length ){
		for (int i = 0; i < length; i++){
			if (b + i >= frames.length || !frames[a + i].equals(frames[b + i])) return false;
		}
		return true;
	}

	// ---- kept on the device ----

	private static FileHandle folder(){
		return FileUtils.getFileHandle(FOLDER);
	}

	//what stopped and the first place in the code: the same stop twice is one report
	private static String sameAs( String report ){
		String[] lines = report.split("\n");
		String what = lines.length > 1 ? lines[1] : "";
		for (int i = 2; i < lines.length; i++){
			if (lines[i].startsWith("  ")) return what + lines[i];
		}
		return what;
	}

	//every stop, crash and error message is its own report. A caught error waiting already is not added again
	static synchronized void add( String report ){
		ArrayList<String> waiting = waiting();
		if (report.split("\n", 2)[0].endsWith("| " + Killswitch.Kind.CAUGHT)){
			for (String w : waiting){
				if (sameAs(read(w)).equals(sameAs(report))) return;
			}
		}
		folder().mkdirs();
		String name = String.format(java.util.Locale.ENGLISH, "%013d-%03d.txt", System.currentTimeMillis(), ++added % 1000);
		folder().child(name).writeString(report, false, "UTF-8");
		waiting.add(name);
		for (int i = 0; i < waiting.size() - KEEP; i++){
			folder().child(waiting.get(i)).delete();
		}
	}

	//oldest first
	static synchronized ArrayList<String> waiting(){
		ArrayList<String> names = new ArrayList<>();
		FileHandle dir = folder();
		if (dir.isDirectory()){
			for (FileHandle f : dir.list()){
				if (f.name().endsWith(".txt")) names.add(f.name());
			}
		}
		String[] sorted = names.toArray(new String[0]);
		Arrays.sort(sorted);
		return new ArrayList<>(Arrays.asList(sorted));
	}

	static String read( String name ){
		try {
			return folder().child(name).readString("UTF-8");
		} catch (Exception e){
			return "";
		}
	}

	private static synchronized void forget( String name ){
		folder().child(name).delete();
	}

	private static void forgetAll(){
		for (String name : waiting()) forget(name);
	}

	// ---- sending ----

	/** TitleScene: asks the first time there is a report, then sends what is waiting. True if it asked. */
	public static boolean atTitle( Scene title ){
		if (!available()) return false;
		if (GameSettings.getBoolean(ASKED, false)){
			send();
			return false;
		}
		if (waiting().isEmpty()) return false;
		title.add(new WndOptions(Icons.get(Icons.WARNING), Messages.get(ErrorReports.class, "title"),
				Messages.get(ErrorReports.class, "ask"),
				Messages.get(ErrorReports.class, "yes"), Messages.get(ErrorReports.class, "no")){
			@Override
			protected void onSelect( int index ) {
				allow(index == 0);
			}
		});
		return true;
	}

	//one at a time, oldest first. With no connection they wait for the next time
	public static synchronized void send(){
		if (sending || !available() || !allowed() || !Firebase.canSend()) return;
		ArrayList<String> waiting = waiting();
		if (waiting.isEmpty()) return;
		sending = true;
		final String name = waiting.get(0);
		Firebase.add("reports", "rgates", "r", GATES, read(name), MAX_LENGTH, TRIES, sent -> {
			if (sent) forget(name);
			sending = false;
			if (sent) send();
		});
	}
}
