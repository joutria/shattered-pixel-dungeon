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

import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.GameSettings;

/**
 * Sends the notes of finished runs (RunLog) by themselves, without anything that says who played. The address is a
 * Firebase Realtime Database (Firebase.java) whose rules only let anyone add new runs, never read or change them, so there is
 * no key to hide in the game. A run goes in through one of GATES gates, each open once an hour: that is all an
 * abuser can write, whoever they are (docs/fork/BALANCE.md has the rules). The player is asked once and can change
 * their mind in the run log window. While the address is empty, nothing is asked or sent.
 */
public class RunLogSender {

	static final int MAX_LENGTH = 15000; //the same limit as in the rules
	private static final int GATES = 10; //also as in the rules
	private static final int TRIES = 4; //gates tried for one run before leaving it for another time

	//asked again from v2.7.13, when the log began to say how a run ended: the last messages and the errors caught
	private static final String ASKED = "fork_run_log_asked_2";
	private static final String ALLOWED = "fork_run_log_send";

	private static volatile boolean sending = false;

	public static boolean available(){
		return Firebase.configured() && ForkSettings.on(ForkSettings.Feature.RUN_LOG);
	}

	public static boolean allowed(){
		return GameSettings.getBoolean(ASKED, false) && GameSettings.getBoolean(ALLOWED, false);
	}

	public static void allow( boolean value ){
		GameSettings.put(ASKED, true);
		GameSettings.put(ALLOWED, value);
		if (value) send();
	}

	//TitleScene: asks the first time there is a finished run, then sends what is waiting
	public static void atTitle( Scene title ){
		if (!available()) return;
		if (GameSettings.getBoolean(ASKED, false)){
			send();
		} else if (!RunLog.runs().isEmpty()){
			title.add(new WndOptions(Icons.get(Icons.NEWS), Messages.get(RunLogSender.class, "title"),
					Messages.get(RunLogSender.class, "ask"),
					Messages.get(RunLogSender.class, "yes"), Messages.get(RunLogSender.class, "no")){
				@Override
				protected void onSelect( int index ) {
					allow(index == 0);
				}
			});
		}
	}

	//one at a time, the rest follow when it arrives. With no connection they wait for the next time
	public static synchronized void send(){
		if (sending || !available() || !allowed() || !Firebase.canSend()) return;
		java.util.ArrayList<String> waiting = RunLog.unsent();
		if (waiting.isEmpty()) return;
		sending = true;
		final String run = waiting.get(waiting.size() - 1);
		Firebase.add("runs", "gates", "g", GATES, run, MAX_LENGTH, TRIES, sent -> {
			if (sent) RunLog.markSent(run);
			sending = false;
			if (sent) send();
		});
	}
}
