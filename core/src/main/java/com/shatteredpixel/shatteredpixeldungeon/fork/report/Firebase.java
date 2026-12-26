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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.watabou.noosa.Game;

import java.util.Random;

/**
 * Adds one text to the game's Firebase Realtime Database, the way the rules let anyone add and nobody read: under
 * node/<new key>, written together with one of a few gates that names it. Each gate lets one text in per hour, and a
 * closed gate answers 401, so the next one is tried (docs/fork/BALANCE.md has the rules). Used by the run logs and the
 * error reports, each with their own node and gates.
 */
class Firebase {

	//the database's own address, like https://<name>-default-rtdb.firebaseio.com, without a slash at the end
	static final String DATABASE = "https://crossroads-pixel-dungeon-default-rtdb.firebaseio.com";
	private static final int TIMEOUT = 15000;

	interface Done {
		void done( boolean sent );
	}

	static boolean configured(){
		return !DATABASE.isEmpty();
	}

	//on mobile data too, unless the player asked the game to use the internet only on Wi-Fi (Settings, Data)
	static boolean canSend(){
		return !SPDSettings.WiFi() || Game.platform.connectedToUnmeteredNetwork();
	}

	/** gateName is the gate's letter and gates how many there are: "g" and 10 make g0 to g9. */
	static void add( String node, String gateNode, String gateName, int gates, String text, int maxLength, int tries, Done done ){
		post(node, gateNode, gateName, gates, text, maxLength, new Random().nextInt(gates), tries, done);
	}

	private static void post( final String node, final String gateNode, final String gateName, final int gates,
	                          final String text, final int maxLength, final int gate, final int tries, final Done done ){
		try {
			//a PATCH writes the text and its gate at once, but the desktop's connections only know POST
			Net.HttpRequest post = new Net.HttpRequest(Net.HttpMethods.POST);
			post.setUrl(DATABASE + "/.json");
			post.setTimeOut(TIMEOUT);
			post.setHeader("X-HTTP-Method-Override", "PATCH");
			post.setHeader("Content-Type", "application/json; charset=UTF-8");
			post.setContent(json(node, gateNode, text, maxLength, newKey(), gateName + gate));
			Gdx.net.sendHttpRequest(post, new Net.HttpResponseListener() {
				@Override
				public void handleHttpResponse( Net.HttpResponse response ) {
					int status = response.getStatus().getStatusCode();
					if (status == 401 && tries > 1){ //someone used this gate less than an hour ago
						post(node, gateNode, gateName, gates, text, maxLength, (gate + 1) % gates, tries - 1, done);
						return;
					}
					done.done(status == 200);
				}
				@Override
				public void failed( Throwable t ) {
					done.done(false);
				}
				@Override
				public void cancelled() {
					done.done(false);
				}
			});
		} catch (Exception e){
			done.done(false);
			ShatteredPixelDungeon.reportException(e);
		}
	}

	//new for every text, so that texts can't be told to be from the same player. Not from the game's own dice
	private static String newKey(){
		return String.format(java.util.Locale.ENGLISH, "%016x", new Random().nextLong());
	}

	//the text and the gate that lets it in, which must name each other. The times are the server's
	static String json( String node, String gateNode, String text, int maxLength, String key, String gate ){
		String at = "\"at\":{\".sv\":\"timestamp\"}";
		return "{\"" + node + "/" + key + "\":{\"log\":\"" + escaped(text, maxLength) + "\",\"gate\":\"" + gate + "\"," + at + "},"
				+ "\"" + gateNode + "/" + gate + "\":{\"run\":\"" + key + "\"," + at + "}}";
	}

	private static String escaped( String text, int maxLength ){
		if (text.length() > maxLength) text = text.substring(0, maxLength);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length(); i++){
			char c = text.charAt(i);
			if (c == '"' || c == '\\') sb.append('\\').append(c);
			else if (c < 32 || c > 126) sb.append(String.format(java.util.Locale.ENGLISH, "\\u%04x", (int) c));
			else sb.append(c);
		}
		return sb.toString();
	}
}
