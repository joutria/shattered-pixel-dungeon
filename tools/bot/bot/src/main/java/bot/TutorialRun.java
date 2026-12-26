package bot;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * mode=tutorial: the tutorial's first room, played with real taps on the screen as a phone sends them (pointer down,
 * a finger that shakes a little, pointer up), not by calling the game's methods.
 *
 *  1. The way the room teaches: tap the magnifying glass in the toolbar, then tap the statue. Its plaque must open
 *     and the room must be done (its gate opens).
 *  2. The room again, by pressing and holding the statue: that must open the plaque and count as well.
 *  3. No enemy of either floor of the tutorial is cunning, so none can call for help.
 *  4. The key's room: a search from the wrong place must say where to stand; walking onto the marked floor and
 *     tapping the magnifying glass twice must find the hidden door; then the key and the locked gate, by taps.
 *
 * Each failure is reported as an error, so verdict.py fails the run.
 */
class TutorialRun {

	static final String T = "com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.";
	static final int FINGER = 7;

	static int step = 0, wait = 0;
	static float until;
	static PointF finger;
	static final List<String> results = new ArrayList<>();
	static Window seen;
	static int seenFor;

	static void fail(String what){
		results.add("FAIL " + what);
		Bot.say("tutorial: FAIL " + what);
		Bot.error("tutorial", new AssertionError(what));
	}

	static void ok(String what){
		results.add("ok " + what);
		Bot.say("tutorial: ok " + what);
	}

	static Object level() throws Exception {
		Method m = Class.forName(T + "Tutorial").getDeclaredMethod("level");
		m.setAccessible(true);
		return m.invoke(null);
	}

	static boolean flag(Object level) throws Exception { return (Boolean) Bot.get(level, "flag"); }
	static boolean done(Object level) throws Exception { return (Boolean) Bot.get(level, "done"); }
	static int room(Object level) throws Exception { return (Integer) Bot.get(level, "room"); }

	static int statue(){
		for (int c = 0; c < Dungeon.level.length(); c++) if (Dungeon.level.map[c] == Terrain.STATUE) return c;
		return -1;
	}

	//where a cell of the map is on the screen
	static PointF onScreen(int cell){
		PointF w = DungeonTilemap.tileCenterToWorld(cell);
		Point p = Camera.main.cameraToScreen(w.x, w.y);
		return new PointF(p.x, p.y);
	}

	//where a button of the interface is on the screen
	static PointF onScreen(Button b){
		Point p = b.camera().cameraToScreen(b.centerX(), b.centerY());
		return new PointF(p.x, p.y);
	}

	static void down(PointF at){
		finger = at;
		PointerEvent.addPointerEvent(new PointerEvent((int) at.x, (int) at.y, FINGER, PointerEvent.Type.DOWN, PointerEvent.LEFT));
	}

	//a finger never stays perfectly still
	static void shake(){
		int dx = (wait % 4) - 1, dy = ((wait / 2) % 3) - 1;
		PointerEvent.addIfExisting(new PointerEvent((int) finger.x + dx, (int) finger.y + dy, FINGER, PointerEvent.Type.DOWN));
	}

	static void up(){
		PointerEvent.addPointerEvent(new PointerEvent((int) finger.x, (int) finger.y, FINGER, PointerEvent.Type.UP, PointerEvent.LEFT));
	}

	static boolean idle(Bot bot, Scene s) throws Exception {
		Window w = bot.topWindow(s);
		if (w != null){
			//the room's explanation: its layout and picture checked, then closed as a player would
			if (w != seen){
				seen = w;
				seenFor = 0;
			}
			if (++seenFor == 4){
				String name = w.getClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "");
				Layout.check(w, name);
				Bot.shot("tutorial-" + name);
			}
			if (seenFor >= 10) w.hide();
			return false;
		}
		return Dungeon.hero != null && Dungeon.hero.ready;
	}

	static void tick(Bot bot, Scene s) throws Exception {
		wait++;
		if (pendingUp){ pendingUp = false; up(); return; }
		if (step > 0 && step < 99 && wait > 3000){
			fail("stuck on step " + step);
			step = 99; wait = 0;
		}
		switch (step){
			case 0: //from the title, as "Tutorial" > "from the start" does
				Class.forName(T + "Tutorial").getMethod("start", int.class).invoke(null, 1);
				Bot.say("tutorial: started");
				next();
				return;
			case 1: //in the first room, its explanation closed
				if (!(s instanceof GameScene) || level() == null || !idle(bot, s)) return;
				if (wait < 60) return;
				Bot.shot("tutorial-room-0");
				if (room(level()) != 0 || statue() == -1){ fail("not in the statue's room"); step = 99; wait = 0; return; }
				next();
				return;

			// ---- the magnifying glass, as the room teaches ----
			case 2: {
				if (!idle(bot, s)) return;
				Object toolbar = Bot.get(s, "toolbar");
				Button search = (Button) Bot.get(toolbar, "btnSearch");
				down(onScreen(search));
				next();
				return;
			}
			case 3:
				up();
				next();
				return;
			case 4:
				if (wait < 10) return;
				if (!(Boolean) Bot.get(Bot.get(s, "toolbar"), "examining")){ fail("tapping the magnifying glass doesn't start examining"); step = 99; wait = 0; return; }
				down(onScreen(statue()));
				next();
				return;
			case 5:
				up();
				next();
				return;
			case 6: {
				if (wait < 30) return;
				Window w = bot.topWindow(s);
				Object level = level();
				if (w instanceof WndInfoCell) ok("magnifying glass, then the statue: its plaque opens");
				else fail("magnifying glass, then the statue: no plaque, the top window is " + (w == null ? "none" : w.getClass().getSimpleName()));
				Bot.shot("tutorial-statue-magnifier");
				if (w != null) w.hide();
				if (flag(level)) ok("the room counts the statue as read");
				else fail("the room doesn't count the statue as read");
				next();
				return;
			}
			case 7: //the gate opens once the room is done
				if (wait < 30) return;
				int gate = gate();
				if (done(level()) && Dungeon.level.map[gate] == Terrain.DOOR) ok("the room is done and its gate opens");
				else fail("the room isn't done after reading the statue (done " + done(level()) + ", gate " + Dungeon.level.map[gate] + ")");
				//the same room again, for the other way: the statue not read yet
				set(level(), "flag", false);
				set(level(), "done", false);
				next();
				return;

			// ---- pressing and holding the statue ----
			case 8:
				if (!idle(bot, s) || wait < 30) return;
				if (flag(level())){ fail("the statue still counts as read"); step = 99; wait = 0; return; }
				down(onScreen(statue()));
				until = Game.timeTotal + 3 * Button.longClick;
				next();
				return;
			case 9:
				shake();
				if (Game.timeTotal < until) return;
				up();
				next();
				return;
			case 10: {
				if (wait < 30) return;
				Window w = bot.topWindow(s);
				if (w instanceof WndInfoCell) ok("pressing and holding the statue: its plaque opens");
				else fail("pressing and holding the statue: no plaque, the top window is " + (w == null ? "none" : w.getClass().getSimpleName()));
				Bot.shot("tutorial-statue-hold");
				if (w != null) w.hide();
				if (flag(level())) ok("holding counts the statue as read");
				else fail("holding doesn't count the statue as read");
				next();
				return;
			}

			// ---- nobody in the tutorial calls for help ----
			case 11:
				if (wait < 10) return;
				cunning();
				next();
				return;

			// ---- the key's room: searching the wall ----
			case 12: { //into the room, as walking through its gate would
				if (!idle(bot, s)) return;
				Object level = level();
				hint = false;
				String closer = com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(Class.forName(T + "Tutorial"), "search_closer");
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.update.add(text -> {
					if (text.contains(closer)) hint = true;
					return false;
				});
				//the rats of the fight room, beaten as a player would have before getting here
				for (Mob m : new ArrayList<>(Dungeon.level.mobs)) if (m.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY) m.die(null);
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.appear(Dungeon.hero, (Integer) call(level, "start", SECRET));
				Dungeon.level.occupyCell(Dungeon.hero);
				Dungeon.observe();
				GameScene.updateFog();
				next();
				return;
			}
			case 13: //its explanation read, a search from a wrong place: the right wall, far from the hidden door
				if (!idle(bot, s) || wait < 30) return;
				if (room(level()) != SECRET){ fail("not in the key's room"); step = 99; wait = 0; return; }
				Bot.shot("tutorial-room-3");
				target = hidden() + (Dungeon.level.width() - 2 - 3);
				tap(onScreen(target));
				next();
				return;
			case 14:
			case 18:
				tapUp();
				next();
				return;
			case 15: //standing there: the magnifying glass twice
			case 19:
				if (!idle(bot, s) || wait < 5) return;
				if (Dungeon.hero.pos != target){ walkOn(); if (wait > 900){ Bot.shot("tutorial-walk-" + target); fail("the hero didn't walk to " + target); step = 99; wait = 0; } return; }
				tap(onScreen((Button) Bot.get(Bot.get(s, "toolbar"), "btnSearch")));
				next();
				return;
			case 16:
			case 20:
				if (wait == 1){
					if (step == 20) foundOnTheWay = Dungeon.level.map[hidden()] == Terrain.DOOR;
					tapUp(); return;
				}
				if (wait == 12){ tap(onScreen((Button) Bot.get(Bot.get(s, "toolbar"), "btnSearch"))); return; }
				if (wait == 13){ tapUp(); return; }
				if (wait < 40 || !idle(bot, s)) return;
				next();
				return;
			case 17:
				if (Dungeon.level.map[hidden()] != Terrain.SECRET_DOOR){ fail("a search two rows away found the door"); step = 99; wait = 0; return; }
				if (hint) ok("a search from the wrong place says where to stand");
				else fail("a search from the wrong place finds nothing and says nothing");
				//now the right place: the middle of the marked floor
				target = hidden() + 1;
				foundOnTheWay = false;
				if (Dungeon.level.map[target] != Terrain.EMPTY_SP){ fail("the place to search from isn't marked"); step = 99; wait = 0; return; }
				tap(onScreen(target));
				next();
				return;
			case 21:
				if (Dungeon.level.map[hidden()] == Terrain.DOOR) ok("on the marked floor, the hidden door is found" + (foundOnTheWay ? " (noticed while walking there)" : " by tapping the magnifying glass twice"));
				else { fail("tapping the magnifying glass twice on the marked floor doesn't find the hidden door"); step = 99; wait = 0; return; }
				Bot.shot("tutorial-door-found");
				target = hidden();
				tap(onScreen(target)); //into the doorway first: the closet behind it is dark until then
				next();
				return;
			case 22:
			case 25:
				tapUp();
				next();
				return;
			case 23:
				if (!idle(bot, s) || wait < 5) return;
				if (target == hidden()){
					if (Dungeon.hero.pos != target){ walkOn(); return; }
					target = hidden() - 2; //the key, now in sight
					down(onScreen(target));
					pendingUp = true;
					return;
				}
				if (com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey(1)) == 0){
					walkOn();
					if (wait > 900){ fail("tapping the key didn't pick it up"); step = 99; wait = 0; }
					return;
				}
				ok("the key is picked up");
				next();
				return;
			case 24: { //and the locked gate
				if (!idle(bot, s)) return;
				target = (Integer) call(level(), "gate", SECRET);
				tap(onScreen(target));
				next();
				return;
			}
			case 26:
				if (!idle(bot, s) || wait < 5) return;
				if (Dungeon.level.map[target] == Terrain.LOCKED_DOOR){
					walkOn();
					if (wait > 900){ fail("the key didn't open the gate"); step = 99; wait = 0; }
					return;
				}
				if (done(level())) ok("the gate opens and the room is done");
				else fail("the gate opened but the room isn't done");
				step = 99; wait = 0;
				return;
			default:
				if (wait == 1){
					Bot.say("tutorial: " + results);
					bot.finish("tutorial checked: " + results.size() + " checks, " + results.stream().filter(r -> r.startsWith("FAIL")).count() + " failed");
				}
		}
	}

	static void next(){ step++; wait = 0; }

	static final int SECRET = 3;
	static boolean foundOnTheWay;

	//a player taps again when the hero stops on the way (an enemy, something noticed)
	static void walkOn(){
		if (wait % 60 != 30 || !Dungeon.hero.ready || Dungeon.hero.pos == target) return;
		down(onScreen(target));
		pendingUp = true;
	}
	static boolean pendingUp;
	static int target;
	static volatile boolean hint;

	//a quick tap: down now, up on the next step
	static void tap(PointF at){ down(at); }
	static void tapUp(){ up(); }

	static Object call(Object o, String name, int arg) throws Exception {
		Method m = o.getClass().getDeclaredMethod(name, int.class);
		m.setAccessible(true);
		return m.invoke(o, arg);
	}

	static int hidden() throws Exception {
		Object level = level();
		Method m = level.getClass().getDeclaredMethod("hidden");
		m.setAccessible(true);
		return (Integer) m.invoke(level);
	}

	static void set(Object o, String name, Object value) throws Exception {
		Field f = o.getClass().getDeclaredField(name);
		f.setAccessible(true);
		f.set(o, value);
	}

	static int gate() throws Exception {
		Object level = level();
		Method gate = level.getClass().getDeclaredMethod("gate", int.class);
		gate.setAccessible(true);
		return (Integer) gate.invoke(level, 0);
	}

	//every enemy already on the first floor, and fresh ones of the kinds that the tutorial brings in later
	static void cunning() throws Exception {
		Class<?> traits = Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.ai.MobTraits");
		Method isCunning = traits.getMethod("isCunning", Mob.class);
		int seen = 0, cunning = 0;
		List<Mob> mobs = new ArrayList<>(Dungeon.level.mobs);
		for (int i = 0; i < 200; i++){
			mobs.add(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat());
			mobs.add(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll());
		}
		for (Mob m : mobs){
			if (m.alignment != com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY) continue;
			seen++;
			if ((Boolean) isCunning.invoke(null, m)) cunning++;
		}
		if (cunning == 0) ok("none of " + seen + " tutorial enemies is cunning");
		else fail(cunning + " of " + seen + " tutorial enemies are cunning and could call for help");
	}
}
