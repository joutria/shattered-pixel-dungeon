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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;

/**
 * Stops the game when it can no longer go on by itself, before anything is lost:
 *
 * - ENDLESS_TURNS: the actors keep acting without game time moving on (an actor that acts again and again without
 *   spending time). Seen by counting, on the actor thread itself, so it stops at once and cleanly.
 * - OVERFLOW: a StackOverflowError (or another error of the machine, like running out of memory) in a turn or a frame.
 * - STUCK_TURN: one turn has run for TURN_MS while the screen kept drawing: a loop inside an actor. Seen by the watchdog.
 * - STUCK_SCREEN: a frame has not finished for FRAME_MS while the app was in front. Seen by the watchdog.
 * - STUCK_SPRITE: the turns wait for a sprite that never finishes moving. That one is put right (the sprite is told it
 *   has arrived) and only reported, the run goes on.
 * - LOST_TURN: someone's turn began (an attack, a spell) and what should end it, usually the end of an animation, never came.
 *   Put right too: that turn ends, and whoever had it acts again.
 *
 * Every stop writes a report (ErrorReports, and the crash kept for "Report a bug"), and keeps the run twice (Rescue):
 * the last normal save stays as it was, and a copy of the moment it stopped goes apart. From then on nothing saves over the
 * normal save. The title screen asks which one to continue from.
 *
 * The watchdog only counts time while the game is drawing frames, so a phone that is slow, asleep or with the game in the
 * background never trips it; the limits are many times longer than anything the game does in one turn or frame.
 */
public class Killswitch {

	public enum Kind {
		ENDLESS_TURNS, OVERFLOW, STUCK_TURN, STUCK_SCREEN, STUCK_SPRITE, LOST_TURN,
		//not stops: errors that ErrorReports also sends
		CRASH, CAUGHT, SHOWN;

		//the turns can't go on, but the screen can: the game goes back to the title by itself
		boolean backToTitle(){
			return this == ENDLESS_TURNS || this == OVERFLOW;
		}

		//only reported: the run goes on
		boolean putRight(){
			return this == STUCK_SPRITE || this == LOST_TURN;
		}
	}

	/** What stopped the game, with the stack of where it was stuck when that is known. */
	public static class Stopped extends Error {
		public final Kind kind;
		public Stopped( Kind kind, String message ){
			super(kind + ": " + message);
			this.kind = kind;
		}
		public Stopped( Kind kind, String message, Thread stuck ){
			this(kind, message);
			if (stuck != null) setStackTrace(stuck.getStackTrace());
		}
	}

	//the tests make them short
	static int SAME_TIME_ACTS = 200_000;
	static long TURN_MS = 20_000;
	static long SPRITE_MS = 10_000;
	static long LOST_MS = 15_000;
	static long FRAME_MS = 45_000;
	static long TICK_MS = 500;
	//frames drawn this recently count as the game being on screen
	static long FRESH_MS = 2_000;
	//how long the watchdog waits for the report and the copies before closing the game anyway
	static long RESCUE_MS = 10_000;
	//only a run has anything to lose: the title and loading screens are never stopped
	static java.util.function.BooleanSupplier inRun = () -> Game.instance != null && Game.scene() instanceof GameScene;

	//the app's state, not a run's: kept in one object so nothing here travels with a run by mistake
	private static final class State {
		volatile boolean tripped;
		volatile Kind kind;
		//the actor thread
		volatile Thread actorThread;
		volatile Actor acting;
		volatile long acts;
		volatile CharSprite waitingFor;
		volatile long waits;
		float lastNow = Float.NaN;
		int sameTime;
		final String[] lastActors = new String[8];
		//the render thread
		volatile Thread renderThread;
		volatile long frameStart, frameEnd;
		volatile boolean paused;
		volatile Thread watchdog;
	}
	private static final State S = new State();

	public static boolean tripped(){
		return S.tripped;
	}

	// ---- hooks of the actor thread ----

	public static void acting( Actor actor ){
		if (S.actorThread != Thread.currentThread()) S.actorThread = Thread.currentThread();
		S.acting = actor;
		S.acts++;
	}

	public static void acted( Actor actor, float now ){
		S.acting = null;
		if (now == S.lastNow){
			int n = ++S.sameTime;
			if (n > SAME_TIME_ACTS - S.lastActors.length){
				S.lastActors[n % S.lastActors.length] = name(actor);
			}
			if (n > SAME_TIME_ACTS){
				S.sameTime = 0;
				throw new Stopped(Kind.ENDLESS_TURNS, SAME_TIME_ACTS + " turns in a row"
						+ " without game time moving on. Last actors: " + String.join(", ", S.lastActors));
			}
		} else {
			S.lastNow = now;
			S.sameTime = 0;
		}
	}

	public static void waitingFor( CharSprite sprite ){
		S.waitingFor = sprite;
		if (sprite != null) S.waits++;
	}

	/** GameScene's actor thread ended with this error: true if it was stopped here and nothing else has to be done. */
	public static boolean actorThreadStopped( Error e ){
		//the turn it happened in: an overflow's own stack is often only the circle, cut before where it began
		Actor in = S.acting;
		S.acting = null;
		S.waitingFor = null;
		if (e instanceof Stopped){
			trip(((Stopped) e).kind, e);
			return true;
		}
		if (e instanceof VirtualMachineError){
			trip(Kind.OVERFLOW, wrapped("in a turn of " + name(in), e));
			return true;
		}
		return false;
	}

	private static Stopped wrapped( String where, Throwable e ){
		Stopped s = new Stopped(Kind.OVERFLOW, e.getClass().getSimpleName() + " " + where);
		s.setStackTrace(new StackTraceElement[0]);
		s.initCause(e);
		return s;
	}

	// ---- hooks of the render thread ----

	public static void frameStarted(){
		if (S.renderThread != Thread.currentThread()) S.renderThread = Thread.currentThread();
		S.frameStart = System.nanoTime();
	}

	public static void frameEnded(){
		S.frameEnd = System.nanoTime();
	}

	public static void paused( boolean paused ){
		S.paused = paused;
	}

	/** An error of the machine in a frame: the run is kept and reported here, and the crash screen shows it as before. */
	public static void renderStopped( VirtualMachineError e ){
		Scene scene = Game.scene();
		trip(Kind.OVERFLOW, wrapped("in a frame of " + (scene == null ? "no scene" : scene.getClass().getSimpleName()), e));
	}

	// ---- the watchdog ----

	public static synchronized void startWatchdog(){
		if (S.watchdog != null && S.watchdog.isAlive()) return;
		Thread t = new Thread(Killswitch::watch, "Crossroads watchdog");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		S.watchdog = t;
		t.start();
	}

	//the turns are stopped in the middle of someone's, and not because the player has something to choose or to do
	private static Actor lostTurn(){
		Actor whose = Actor.turnOf();
		Thread actor = S.actorThread;
		if (whose == null || S.acting != null || S.waitingFor != null || actor == null || !actor.isAlive()
				|| actor.getState() != Thread.State.WAITING) return null;
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.ready || GameScene.interfaceBlockingHero()) return null;
		return whose;
	}

	private static String describe( Actor actor ){
		if (!(actor instanceof Char)) return name(actor);
		CharSprite sprite = ((Char) actor).sprite;
		String does = actor instanceof Hero && ((Hero) actor).curAction != null ? " doing " + name(((Hero) actor).curAction) : "";
		return name(actor) + does + (sprite == null ? " with no sprite" : " with " + sprite.animation());
	}

	private static void watch(){
		Actor seenLost = null;
		long lostActs = -1, lostMs = 0;
		long seenActs = -1, busyMs = 0, seenWaits = -1, waitMs = 0, seenFrame = -1, frameMs = 0;
		while (true){
			try {
				Thread.sleep(TICK_MS);
			} catch (InterruptedException e){
				return;
			}
			try {
				long now = System.nanoTime();
				boolean inRun = Killswitch.inRun.getAsBoolean();
				boolean fresh = !S.paused && S.frameEnd != 0 && (now - S.frameEnd) / 1_000_000 < FRESH_MS;

				//a frame that doesn't end. Only in a run: the title or loading screens lose nothing. Counted in the watchdog's
				//own ticks, so a computer that slept in the middle of a frame doesn't count the time it slept
				long frameStart = S.frameStart, frameEnd = S.frameEnd;
				if (!inRun || S.paused || frameEnd == 0 || frameStart <= frameEnd || frameStart != seenFrame){
					seenFrame = frameStart;
					frameMs = 0;
				} else {
					frameMs += TICK_MS;
					if (frameMs >= FRAME_MS && !S.tripped){
						stuckScreen();
						continue;
					}
				}

				//a turn that doesn't end, counted only while the screen keeps drawing
				Thread actor = S.actorThread;
				boolean busy = S.acting != null && actor != null && actor.isAlive()
						&& actor.getState() == Thread.State.RUNNABLE;
				if (!busy || S.acts != seenActs){
					seenActs = S.acts;
					busyMs = 0;
				} else if (fresh && inRun){
					busyMs += TICK_MS;
					if (busyMs >= TURN_MS && !S.tripped){
						Actor stuckOn = S.acting;
						Stopped s = new Stopped(Kind.STUCK_TURN, "one turn of " + name(stuckOn) + " ran for "
								+ busyMs / 1000 + " seconds", actor);
						tripAside(Kind.STUCK_TURN, s);
						//the turn can't be stopped from outside: the game closes through its crash screen
						Game.runOnRenderThread(() -> { throw s; });
						busyMs = Long.MIN_VALUE / 2;
					}
				}

				//turns waiting for a sprite that never arrives
				CharSprite sprite = S.waitingFor;
				if (sprite == null || S.waits != seenWaits){
					seenWaits = S.waits;
					waitMs = 0;
				} else if (fresh && inRun){
					waitMs += TICK_MS;
					if (waitMs >= SPRITE_MS){
						waitMs = 0;
						Stopped s = new Stopped(Kind.STUCK_SPRITE, "the turns waited " + SPRITE_MS / 1000
								+ " seconds for " + name(sprite.ch) + "'s sprite (" + sprite.getClass().getSimpleName()
								+ ") to finish moving", actor);
						//reported first, from the state it was stuck in
						trip(Kind.STUCK_SPRITE, s);
						synchronized (sprite){
							sprite.isMoving = false;
							sprite.notifyAll();
						}
					}
				}

				//a turn that nobody ends
				Actor lost = lostTurn();
				if (lost == null || lost != seenLost || S.acts != lostActs){
					seenLost = lost;
					lostActs = S.acts;
					lostMs = 0;
				} else if (fresh && inRun && !S.tripped){
					lostMs += TICK_MS;
					if (lostMs >= LOST_MS){
						lostMs = 0;
						trip(Kind.LOST_TURN, new Stopped(Kind.LOST_TURN, "nothing ended the turn of " + describe(lost)
								+ " in " + LOST_MS / 1000 + " seconds"));
						lost.next();
					}
				}
			} catch (Throwable t){
				//the watchdog never dies of what it watches
			}
		}
	}

	private static void stuckScreen(){
		Thread render = S.renderThread;
		Stopped s = new Stopped(Kind.STUCK_SCREEN, "a frame did not end in " + FRAME_MS / 1000 + " seconds", render);
		tripAside(Kind.STUCK_SCREEN, s);
		//the screen is stuck, so this thread hands the error to the crash screen, which closes the game
		Thread.UncaughtExceptionHandler h = Thread.getDefaultUncaughtExceptionHandler();
		if (h != null) h.uncaughtException(render != null ? render : Thread.currentThread(), s);
	}

	//saving reads what the stuck thread may hold: if it waits too long, the game still closes, with its last save untouched
	private static void tripAside( Kind kind, Stopped s ){
		Thread t = new Thread(() -> trip(kind, s), "Crossroads rescue");
		t.setDaemon(true);
		t.start();
		try {
			t.join(RESCUE_MS);
		} catch (InterruptedException e){
			//closing anyway
		}
	}

	private static String name( Object o ){
		return o == null ? "nobody" : o.getClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "");
	}

	// ---- what a stop does ----

	static void trip( Kind kind, Throwable error ){
		synchronized (Killswitch.class){
			if (S.tripped) return;
			if (!kind.putRight()){
				S.tripped = true;
				S.kind = kind;
			}
		}
		String report = ErrorReports.report(kind, error);
		try {
			ErrorReports.add(report);
		} catch (Throwable t){
			//nothing more to keep it in
		}
		try {
			Game.reportException(error);
		} catch (Throwable t){
			//the log may already be gone
		}
		if (kind.putRight()) return;
		BugReport.keepCrash(report);
		Rescue.write(kind);
		if (kind.backToTitle() && Game.instance != null && Game.scene() instanceof GameScene){
			Game.runOnRenderThread(Killswitch::showStopped);
		}
	}

	private static void showStopped(){
		Scene scene = Game.scene();
		if (!(scene instanceof GameScene)) return;
		Kind kind = S.kind;
		String why = Messages.get(Killswitch.class, kind == Kind.OVERFLOW ? "why_overflow" : "why_endless");
		GameScene.show(new WndOptions(Icons.get(Icons.WARNING), Messages.get(Killswitch.class, "title"),
				Messages.get(Killswitch.class, "stopped", why) + "\n\n"
						+ Messages.get(Killswitch.class, Rescue.pending() != null ? "kept" : "kept_old"),
				Messages.get(Killswitch.class, "to_title")){
			@Override
			protected void onSelect( int index ){
				ShatteredPixelDungeon.switchNoFade(TitleScene.class);
			}
			@Override
			public void onBackPressed(){
				hide();
				onSelect(0);
			}
		});
	}

	// ---- the title ----

	/** TitleScene: true if it showed something that has to be answered first. */
	public static boolean atTitle( Scene title ){
		Thread actor = S.actorThread;
		if (S.tripped && (actor == null || !actor.isAlive())){
			//the turns that stopped are over: a run started now begins clean
			S.tripped = false;
			S.acting = null;
			S.waitingFor = null;
			S.sameTime = 0;
			S.lastNow = Float.NaN;
		}
		return Rescue.atTitle(title);
	}

	//the tests start each case clean
	static void reset(){
		S.tripped = false;
		S.kind = null;
		S.acting = null;
		S.waitingFor = null;
		S.sameTime = 0;
		S.lastNow = Float.NaN;
	}
}
