package bot;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3FileHandle;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.utils.ScreenUtils;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.desktop.DesktopPlatformSupport;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Scene;
import com.watabou.utils.FileUtils;
import com.watabou.utils.Point;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Plays the real desktop game on its own: random but plausible moves, every item's actions, every window's
 * buttons. Records what the game reports as a crash, what freezes, and pictures of every new window.
 *
 * java bot.Bot key=value ...   out=DIR mode=play|continue|ui|tutorial lang=en|es w=405 h=720 scale=3 seed=1 hero=0
 *                              scenario=mine (the blacksmith's gnoll quest: dig to the geomancer and kill it)
 *                              minutes=10 floors=99 items=all|none saveAt=FLOOR (save and quit there)
 */
public class Bot extends ShatteredPixelDungeon {

	static final Map<String, String> arg = new HashMap<>();
	static File out;
	static PrintWriter log;
	static final Map<String, Integer> errors = new LinkedHashMap<>();
	static final Map<String, String> errorText = new LinkedHashMap<>();
	static Random rnd;
	static String lastAction = "";
	static long started;
	static volatile long lastFrame = 0;

	public static void main(String[] args) throws Exception {
		for (String a : args){ int i = a.indexOf('='); arg.put(a.substring(0, i), a.substring(i + 1)); }
		out = new File(arg.getOrDefault("out", "/tmp/bot"));
		new File(out, "shots").mkdirs();
		log = new PrintWriter(new FileWriter(new File(out, "log.txt"), true), true);
		rnd = new Random(Long.parseLong(arg.getOrDefault("seed", "1")));
		started = System.currentTimeMillis();

		Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
			//scenario=freeze-turn: the killswitch closes the game through its crash screen, as it does for players
			if (self != null && self.expectedStop(e)){
				say("scenario freeze: the game closed, its copy " + (FileUtils.fileExists("game99/rescue.dat") ? "was kept" : "is MISSING"));
				if (!FileUtils.fileExists("game99/rescue.dat")) error("scenario", new IllegalStateException("the stopped run was not kept"));
				self.finish("the killswitch closed the game");
				return;
			}
			error("uncaught in " + t.getName(), e);
		});

		Game.version = arg.getOrDefault("version", "9.9.9-INDEV");
		Game.versionCode = 100000;
		String base = new File(out, "data").getAbsolutePath() + "/";
		new File(base).mkdirs();
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("bot");
		config.setPreferencesConfig(base, Files.FileType.Absolute);
		SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base + SPDSettings.DEFAULT_PREFS_FILE, Files.FileType.Absolute)));
		FileUtils.setDefaultFileProperties(Files.FileType.Absolute, base);
		int w = Integer.parseInt(arg.getOrDefault("w", "405")), h = Integer.parseInt(arg.getOrDefault("h", "720"));
		config.setWindowedMode(w, h);
		config.setResizable(false);
		config.useVsync(false);
		config.setForegroundFPS(0);
		config.setIdleFPS(0);
		config.disableAudio(true);
		SPDSettings.windowResolution(new Point(w, h));
		SPDSettings.scale(Integer.parseInt(arg.getOrDefault("scale", "3")));
		SPDSettings.language("es".equals(arg.get("lang")) ? Languages.SPANISH : Languages.ENGLISH);
		SPDSettings.intro(false);
		SPDSettings.interfaceSize(0);
		SPDSettings.music(false);
		SPDSettings.soundFx(false);
		try { SPDSettings.class.getMethod("fullscreen", boolean.class).invoke(null, false); } catch (Exception ignored) {}
		say("start " + arg);
		//a game that stops drawing is stuck where the bot can't see it: say where every thread is, and stop
		Thread watchdog = new Thread(() -> {
			long seen = -1, since = System.currentTimeMillis();
			while (true){
				try { Thread.sleep(5000); } catch (InterruptedException e){ return; }
				if (lastFrame != seen){ seen = lastFrame; since = System.currentTimeMillis(); continue; }
				if (seen > 0 && System.currentTimeMillis() - since > 60_000){
					StringBuilder dump = new StringBuilder();
					for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()){
						dump.append(e.getKey().getName()).append("\n");
						for (StackTraceElement st : e.getValue()) dump.append("   ").append(st).append("\n");
					}
					say("no frame drawn for 60 seconds after " + lastAction + "\n" + dump);
					error("freeze", new IllegalStateException("the game drew no frame for 60 seconds after " + lastAction + "\n" + dump));
					try (PrintWriter p = new PrintWriter(new FileWriter(new File(out, "summary.txt")))){
						p.println("why: the game froze");
						p.println("distinct errors " + errors.size());
					} catch (Exception ignored) {}
					Runtime.getRuntime().halt(0);
				}
			}
		}, "bot watchdog");
		watchdog.setDaemon(true);
		watchdog.start();
		self = new Bot();
		new Lwjgl3Application(self, config);
	}

	public Bot(){ super(new DesktopPlatformSupport()); }

	static void say(String s){
		log.println(String.format("[%6.1fs] %s", (System.currentTimeMillis() - started) / 1000f, s));
	}

	static synchronized void error(String where, Throwable e){
		StringWriter sw = new StringWriter();
		e.printStackTrace(new PrintWriter(sw));
		String[] lines = sw.toString().split("\n");
		StringBuilder key = new StringBuilder(lines[0]);
		int n = 0;
		for (int i = 1; i < lines.length && n < 4; i++){
			if (lines[i].contains("at java.") || lines[i].contains("at jdk.")) continue;
			key.append(" | ").append(lines[i].trim()); n++;
		}
		String k = key.toString();
		errors.merge(k, 1, Integer::sum);
		if (!errorText.containsKey(k)){
			StringBuilder full = new StringBuilder();
			full.append("where: ").append(where).append("\nlast action: ").append(lastAction)
				.append("\ndepth: ").append(Dungeon.depth).append("/").append(Dungeon.branch)
				.append(Dungeon.level != null ? " " + Dungeon.level.getClass().getSimpleName() : "").append("\n");
			for (int i = 0; i < Math.min(lines.length, 40); i++) full.append(lines[i]).append("\n");
			errorText.put(k, full.toString());
			say("ERROR " + where + ": " + lines[0] + " after " + lastAction);
		}
		writeErrors();
	}

	static synchronized void writeErrors(){
		try (PrintWriter p = new PrintWriter(new FileWriter(new File(out, "errors.txt")))){
			for (Map.Entry<String, Integer> e : errors.entrySet()){
				p.println("==== " + e.getValue() + "x");
				p.println(errorText.get(e.getKey()));
			}
		} catch (Exception ignored) {}
	}

	@Override
	protected void logException(Throwable tr){
		if (expectedStop(tr)) return;
		error("reported by the game", tr);
	}

	// ---------------------------------------------------------------- the frame loop

	int frame = 0;
	String state = "boot";
	int floorsDone = 0;
	int actionsOnFloor = 0;
	int lastPos = -1, samePos = 0;
	int notReady = 0;
	String lastLevelKey = "";
	Window currentWnd = null; int wndFrames = 0; int wndActions = 0;
	Set<String> shotWindows = new HashSet<>();
	Map<String, Integer> windowCount = new HashMap<>();
	List<Class<? extends Item>> pool;
	int handedOut = 0;
	boolean done = false;
	int games = 0;
	int heroActions = 0;
	int deadFrames = 0;
	int reloads = 0;

	@Override
	public void render(){
		try {
			super.render();
		} catch (Throwable t){
			if (!expectedStop(t)) error("render/update", t);
		}
		if (done) return;
		try {
			Game.timeScale = 3f;
			tick();
		} catch (Throwable t){
			error("bot tick (" + state + ")", t);
		}
	}

	double minutes(){ return (System.currentTimeMillis() - started) / 60000.0; }

	void tick() throws Exception {
		frame++;
		lastFrame = frame;
		Scene s = Game.scene();
		if (minutes() > Double.parseDouble(arg.getOrDefault("minutes", "10"))){
			finish("time is up");
			return;
		}
		switch (state){
			case "boot":
				if (frame == 5 || frame == 25) say("screen " + Gdx.graphics.getWidth() + "x" + Gdx.graphics.getHeight() + " back buffer " + Gdx.graphics.getBackBufferWidth() + "x" + Gdx.graphics.getBackBufferHeight() + " game " + Game.width + "x" + Game.height);
				if (frame == 10) Gdx.graphics.setWindowedMode(Integer.parseInt(arg.getOrDefault("w", "405")), Integer.parseInt(arg.getOrDefault("h", "720")));
				if (frame < 30) return;
				if (!(s instanceof TitleScene)){
					if (frame == 30) Game.switchScene(TitleScene.class);
					if (frame > 400) say("still not on the title: " + (s == null ? null : s.getClass().getSimpleName()));
					return;
				}
				shot("title");
				features();
				String mode = arg.getOrDefault("mode", "play");
				if (mode.equals("continue")){
					GamesInProgress.curSlot = 1;
					Dungeon.hero = null;
					InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
					Game.switchScene(InterlevelScene.class);
					say("continuing the save in slot 1");
				} else if (mode.equals("ui")){
					state = "ui";
					return;
				} else if (mode.equals("tutorial")){
					state = "tutorial";
					return;
				} else {
					newGame();
				}
				state = "play";
				return;
			case "play":
				play(s);
				return;
			case "ui":
				Ui.tick(this, s);
				return;
			case "tutorial":
				TutorialRun.tick(this, s);
				return;
		}
	}

	void features(){
		try {
			Class<?> fs = Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings");
			Class<?> feat = Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings$Feature");
			Method set = fs.getMethod("set", feat, boolean.class);
			String which = arg.getOrDefault("features", "all");
			for (Object f : feat.getEnumConstants()){
				boolean on;
				if (which.equals("all")) on = true;
				else if (which.equals("none")) on = false;
				else { Field d = feat.getField("defaultOn"); on = d.getBoolean(f); }
				if (f.toString().equals("RUN_LOG")) on = false; //never send anything anywhere
				set.invoke(null, f, on);
			}
			say("features: " + which);
		} catch (Throwable t){ error("features", t); }
	}

	void newGame(){
		games++;
		HeroClass[] classes = HeroClass.values();
		int hc = Integer.parseInt(arg.getOrDefault("hero", "-1"));
		HeroClass c = hc >= 0 ? classes[hc % classes.length] : classes[rnd.nextInt(classes.length)];
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = c;
		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.initSeed();
		InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
		Game.switchScene(InterlevelScene.class);
		floorsDone = 0;
		handedOut = 0;
		say("new game " + games + " as " + c + ", seed " + Dungeon.seed);
	}

	void finish(String why){
		done = true;
		say("finish: " + why + "; floors " + floorsDone + ", hero actions " + heroActions + ", reloads " + reloads
				+ ", windows " + windowCount);
		writeErrors();
		try (PrintWriter p = new PrintWriter(new FileWriter(new File(out, "summary.txt")))){
			p.println("why: " + why);
			p.println("games " + games + ", floors " + floorsDone + ", hero actions " + heroActions + ", reloads " + reloads);
			p.println("distinct errors " + errors.size());
			List<String> ws = new ArrayList<>(windowCount.keySet()); Collections.sort(ws);
			for (String w : ws) p.println("window " + w + " x" + windowCount.get(w));
		} catch (Exception ignored) {}
		Gdx.app.exit();
		new Thread(() -> { try { Thread.sleep(5000); } catch (Exception ignored) {} try { Object a = Class.forName("org.jacoco.agent.rt.RT").getMethod("getAgent").invoke(null); a.getClass().getMethod("dump", boolean.class).invoke(a, false); } catch (Throwable ignored) {} Runtime.getRuntime().halt(0); }).start();
	}

	// ---------------------------------------------------------------- playing

	static Object getStatic(Class<?> c, String f) throws Exception {
		Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(null);
	}
	static Object get(Object o, String f) throws Exception {
		Class<?> c = o.getClass();
		while (c != null){
			try { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); }
			catch (NoSuchFieldException e){ c = c.getSuperclass(); }
		}
		throw new NoSuchFieldException(f);
	}

	@SuppressWarnings("unchecked")
	static List<Gizmo> members(Object group) throws Exception {
		return (List<Gizmo>) get(group, "members");
	}

	Window topWindow(Scene s) throws Exception {
		Window w = null;
		List<Gizmo> m = members(s);
		synchronized (s){ for (Gizmo g : new ArrayList<>(m)) if (g instanceof Window && g.alive) w = (Window) g; }
		return w;
	}

	void play(Scene s) throws Exception {
		if (freezeOutside(s)) return;
		if (!(s instanceof GameScene)){
			notReady++;
			if (notReady % 300 == 0 && s != null){
				//a scene waiting for a tap, like the first visit to a region
				List<Button> bs = new ArrayList<>();
				Layout.buttons(s, bs);
				Object cont = null;
				try { cont = get(s, "btnContinue"); } catch (NoSuchFieldException none) {}
				if (cont instanceof Button && ((Button) cont).active){
					lastAction = "press continue in " + s.getClass().getSimpleName();
					Method click = Button.class.getDeclaredMethod("onClick"); click.setAccessible(true); click.invoke(cont);
				} else if (notReady % 900 == 0 && !(s instanceof InterlevelScene)){
					lastAction = "back out of " + s.getClass().getSimpleName();
					Method back = Scene.class.getDeclaredMethod("onBackPressed"); back.setAccessible(true); back.invoke(s);
				} else if (!bs.isEmpty()){
					Button b = bs.get(0);
					for (Button x : bs) if (x.width() > b.width()) b = x;
					lastAction = "press " + Layout.label(b) + " in " + s.getClass().getSimpleName();
					Method click = Button.class.getDeclaredMethod("onClick"); click.setAccessible(true); click.invoke(b);
				}
			}
			if (notReady % 600 == 0) say("not in the game for " + notReady + " frames: " + (s == null ? null : s.getClass().getSimpleName()));
			if (notReady > 3000){
				shot("stuck-outside-" + (s == null ? "null" : s.getClass().getSimpleName()));
				error("stuck", new IllegalStateException("not back in the game after 3000 frames, on " + (s == null ? null : s.getClass().getName())));
				notReady = 0;
				newGame();
			}
			return;
		}
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		if (!hero.isAlive()){
			deadFrames++;
			if (deadFrames == 1){ say("the hero died on " + Dungeon.depth + " after " + lastAction); shot("death-" + games); }
			Window dw = topWindow(s);
			if (dw != null && deadFrames < 600){ window(dw); return; }
			if (deadFrames > 300){ deadFrames = 0; newGame(); }
			return;
		}
		deadFrames = 0;
		//a hero who can't die, so the bot gets everywhere
		if (hero.HP < hero.HT) hero.HP = hero.HT;
		Hunger hunger = hero.buff(Hunger.class);
		if (hunger != null && frame % 100 == 0) hunger.satisfy(300);

		String levelKey = Dungeon.depth + "/" + Dungeon.branch + " " + (Dungeon.level == null ? "" : Dungeon.level.getClass().getSimpleName());
		if (!levelKey.equals(lastLevelKey)){
			lastLevelKey = levelKey;
			floorsDone++;
			actionsOnFloor = 0;
			say("floor " + levelKey + " (" + floorsDone + ")");
			shot("floor-" + floorsDone + "-" + Dungeon.depth + "-" + Dungeon.branch);
			int saveAt = Integer.parseInt(arg.getOrDefault("saveAt", "0"));
			if (floorsDone == 1 && arg.getOrDefault("mode", "play").equals("continue")) dumpInventory(hero, "inventory-loaded.txt");
			if (saveAt > 0 && floorsDone >= saveAt){
				dumpInventory(hero, "inventory-saved.txt");
				Dungeon.saveAll();
				finish("saved on floor " + levelKey + " for later");
				return;
			}
			if (floorsDone >= Integer.parseInt(arg.getOrDefault("floors", "9999"))){
				finish("enough floors");
				return;
			}
			handOut(hero);
			if (hero.HTBoost < 400){ hero.HTBoost = 400; hero.updateHT(true); }
		}

		Window w = topWindow(s);
		if (w != null){
			window(w);
			return;
		}
		currentWnd = null;

		//an item waiting for a cell
		Object selector = getStatic(GameScene.class, "cellSelector");
		Object listener = get(selector, "listener");
		Object def = getStatic(GameScene.class, "defaultCellListener");
		if (listener != null && listener != def){
			if (frame % 3 != 0) return;
			int cell = pickTarget(hero);
			lastAction = "cell " + cell + " for " + listener.getClass().getName();
			GameScene.handleCell(cell);
			return;
		}
		//an item waiting for an item (inventory pane)
		Object inv = get(s, "inventory");
		if (inv != null && (Boolean) inv.getClass().getMethod("isSelecting").invoke(inv)){
			WndBag.ItemSelector sel = (WndBag.ItemSelector) inv.getClass().getMethod("getSelector").invoke(inv);
			chooseItem(sel);
			Field f = inv.getClass().getDeclaredField("selector"); f.setAccessible(true); f.set(inv, null);
			return;
		}

		if (!hero.ready){
			notReady++;
			//varied=1: the screen is made again (a turned phone, a changed setting) while something is in the air
			if (phase == 1 && !redoneInFlight && "1".equals(arg.get("varied")) && rocksFlying() && rnd.nextInt(4) == 0){
				redoneInFlight = true; //once: making the screen again also wakes a game that froze
				say("screen made again with rocks in the air");
				lastAction = "screen made again in the middle of " + lastAction;
				reloads++;
				ShatteredPixelDungeon.seamlessResetScene();
				return;
			}
			if (notReady == 2000 && !freezing()){
				shot("hero-not-ready-" + Dungeon.depth);
				StringBuilder dump = new StringBuilder();
				for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()){
					if (!e.getKey().getName().toLowerCase().contains("actor") && e.getKey() != Thread.currentThread()) continue;
					dump.append(e.getKey().getName()).append("\n");
					for (StackTraceElement st : e.getValue()) dump.append("   ").append(st).append("\n");
				}
				say("hero not ready for 2000 frames after " + lastAction + "\n" + dump);
				error("freeze", new IllegalStateException("hero not ready for 2000 frames after " + lastAction));
			}
			return;
		}
		notReady = 0;
		if (frame % 2 != 0) return;
		heroActions++;
		actionsOnFloor++;

		if (hero.pos == lastPos) samePos++; else { samePos = 0; lastPos = hero.pos; }

		//every so often: save, quit and continue
		if (heroActions % 700 == 0){
			reloads++;
			lastAction = "save and continue";
			Dungeon.saveAll();
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
			return;
		}

		if (scenario(hero)) return;

		int roll = rnd.nextInt(100);
		int limit = Integer.parseInt(arg.getOrDefault("perFloor", "250"));
		if (actionsOnFloor > limit || samePos > 40){
			//leave: by the stairs if they can be reached, else straight down
			LevelTransition t = pickTransition(Dungeon.level);
			if (t != null && samePos < 20 && actionsOnFloor < limit + 60){
				lastAction = "tap stairs " + t.type + " at " + t.cell();
				GameScene.handleCell(t.cell());
			} else {
				lastAction = "straight down from " + Dungeon.depth;
				samePos = 0;
				actionsOnFloor = 0;
				InterlevelScene.mode = InterlevelScene.Mode.FALL;
				Game.switchScene(InterlevelScene.class);
			}
			return;
		}
		if (roll < 25){
			useItem(hero);
		} else if (roll < 30){
			useSkill(hero);
		} else {
			Mob near = null;
			for (Mob m : Dungeon.level.mobs){
				if (m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos] && m.isAlive()){
					if (near == null || Dungeon.level.distance(hero.pos, m.pos) < Dungeon.level.distance(hero.pos, near.pos)) near = m;
				}
			}
			int cell;
			if (near != null && roll < 70){
				cell = near.pos;
				lastAction = "tap " + near.getClass().getSimpleName();
			} else if (roll < 80 && Dungeon.level.heaps.size > 0){
				Heap h = Dungeon.level.heaps.valueList().get(rnd.nextInt(Dungeon.level.heaps.size));
				cell = h.pos;
				lastAction = "tap heap " + h.type;
			} else if (roll < 84){
				//talk to whoever is not an enemy
				List<Mob> npcs = new ArrayList<>();
				for (Mob m : Dungeon.level.mobs) if (m.alignment != Char.Alignment.ENEMY) npcs.add(m);
				if (npcs.isEmpty()) return;
				Mob m = npcs.get(rnd.nextInt(npcs.size()));
				cell = m.pos;
				lastAction = "tap " + m.getClass().getSimpleName();
			} else {
				cell = randomPassable(hero);
				lastAction = "walk to " + cell;
			}
			GameScene.handleCell(cell);
		}
	}

	LevelTransition pickTransition(Level l){
		List<LevelTransition> down = new ArrayList<>(), other = new ArrayList<>();
		for (LevelTransition t : l.transitions){
			if (t.type == LevelTransition.Type.REGULAR_EXIT) down.add(t);
			else if (t.type != LevelTransition.Type.REGULAR_ENTRANCE && t.type != LevelTransition.Type.SURFACE) other.add(t);
		}
		if (!other.isEmpty() && rnd.nextInt(3) == 0) return other.get(rnd.nextInt(other.size()));
		if (!down.isEmpty()) return down.get(0);
		return other.isEmpty() ? null : other.get(0);
	}

	int randomPassable(Hero hero){
		Level l = Dungeon.level;
		for (int i = 0; i < 200; i++){
			int c = rnd.nextInt(l.length());
			if (l.passable[c] && (l.visited[c] || l.mapped[c] || rnd.nextInt(4) == 0)) return c;
		}
		return hero.pos;
	}

	int pickTarget(Hero hero){
		Level l = Dungeon.level;
		List<Integer> mobs = new ArrayList<>();
		for (Mob m : l.mobs) if (l.heroFOV[m.pos]) mobs.add(m.pos);
		if (!mobs.isEmpty() && rnd.nextInt(3) > 0) return mobs.get(rnd.nextInt(mobs.size()));
		if (rnd.nextInt(10) == 0) return hero.pos;
		for (int i = 0; i < 200; i++){
			int c = rnd.nextInt(l.length());
			if (l.heroFOV[c]) return c;
		}
		return hero.pos + 1;
	}

	List<Item> allItems(Hero hero){
		List<Item> items = new ArrayList<>();
		for (Item i : hero.belongings) items.add(i);
		return items;
	}

	void useItem(Hero hero){
		List<Item> items = allItems(hero);
		if (items.isEmpty()) return;
		Item it = items.get(rnd.nextInt(items.size()));
		List<String> actions = new ArrayList<>(it.actions(hero));
		if (actions.isEmpty()) return;
		//dropping and throwing are possible but should be rare, or the backpack empties
		String a = actions.get(rnd.nextInt(actions.size()));
		if ((a.equals(Item.AC_DROP) || a.equals(Item.AC_THROW)) && rnd.nextInt(5) > 0){
			a = it.defaultAction() != null ? it.defaultAction() : Item.AC_THROW;
			if (!actions.contains(a) && !a.equals(Item.AC_THROW)) return;
		}
		lastAction = "item " + it.getClass().getName() + " " + a + " (" + it.name() + ")";
		it.execute(hero, a);
	}

	void useSkill(Hero hero){
		try {
			Class<?> sk = Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.skills.Skills");
			@SuppressWarnings("unchecked") List<Item> known = (List<Item>) sk.getMethod("of", Char.class).invoke(null, hero);
			if (known.isEmpty()) { useItem(hero); return; }
			Item s = known.get(rnd.nextInt(known.size()));
			List<String> actions = new ArrayList<>(s.actions(hero));
			String a = s.defaultAction();
			if (a == null && actions.isEmpty()) return;
			if (a == null || rnd.nextInt(3) == 0) a = actions.get(rnd.nextInt(actions.size()));
			lastAction = "skill " + s.getClass().getName() + " " + a;
			s.execute(hero, a);
		} catch (ClassNotFoundException e){
			useItem(hero);
		} catch (Exception e){
			error("using a skill", e);
		}
	}

	void chooseItem(WndBag.ItemSelector sel){
		List<Item> ok = new ArrayList<>();
		for (Item i : allItems(Dungeon.hero)) if (sel.itemSelectable(i)) ok.add(i);
		Item pick = ok.isEmpty() || rnd.nextInt(8) == 0 ? null : ok.get(rnd.nextInt(ok.size()));
		lastAction = "pick " + (pick == null ? "nothing" : pick.getClass().getSimpleName()) + " for " + sel.getClass().getName();
		sel.onSelect(pick);
	}

	void window(Window w) throws Exception {
		if (w != currentWnd){
			currentWnd = w; wndFrames = 0; wndActions = 0;
			String name = w.getClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "");
			windowCount.merge(name, 1, Integer::sum);
		}
		wndFrames++;
		if (wndFrames == 4){
			String name = w.getClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "");
			Layout.check(w, name);
			if (shotWindows.add(name)) shot("wnd-" + name);
		}
		if (wndFrames < 8 || wndFrames % 4 != 0) return;
		if (w instanceof WndBag){
			Object sel = get(w, "selector");
			if (sel != null){
				chooseItem((WndBag.ItemSelector) sel);
				Field f = WndBag.class.getDeclaredField("selector"); f.setAccessible(true); f.set(w, null);
			}
			w.hide();
			return;
		}
		wndActions++;
		List<Button> buttons = new ArrayList<>();
		Layout.buttons(w, buttons);
		if (wndActions > 4 || buttons.isEmpty() || rnd.nextInt(10) < 3){
			lastAction = "close " + w.getClass().getName();
			w.onBackPressed();
			if (w.alive && w.parent != null && wndActions > 6) w.hide();
			return;
		}
		Button b = buttons.get(rnd.nextInt(buttons.size()));
		lastAction = "press " + Layout.label(b) + " in " + w.getClass().getName();
		Method click = Button.class.getDeclaredMethod("onClick");
		click.setAccessible(true);
		click.invoke(b);
	}

	void dumpInventory(Hero hero, String file){
		try (PrintWriter p = new PrintWriter(new FileWriter(new File(out, file)))){
			for (Item i : hero.belongings) p.println("item " + i.getClass().getName() + " x" + i.quantity() + " +" + i.level() + " " + i.name());
			try {
				Class<?> sk = Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.skills.Skills");
				@SuppressWarnings("unchecked") List<Item> known = (List<Item>) sk.getMethod("of", Char.class).invoke(null, hero);
				for (Item i : known) p.println("skill " + i.getClass().getName() + " " + i.name());
			} catch (ClassNotFoundException old) {}
			for (int i = 0; i < 6; i++){
				Item q = Dungeon.quickslot.getItem(i);
				p.println("quickslot " + i + " " + (q == null ? "-" : q.getClass().getName()));
			}
			p.println("depth " + Dungeon.depth + "/" + Dungeon.branch + " gold " + Dungeon.gold + " lvl " + hero.lvl + " str " + hero.STR);
		} catch (Exception e){ error("inventory dump", e); }
	}

	// ---------------------------------------------------------------- scenarios

	//scenario=freeze-endless|overflow|turn|sprite: breaks the turns with the dev menu's killswitch tests. The game must stop
	//(or, for the sprite, go on by itself), keep the run, and continue from the moment it stopped when asked on the title
	static volatile Bot self;
	int freezePhase = 0, freezeLvl, freezeDepth, freezeBranch, freezeFrame;
	volatile boolean stopSeen = false;

	String freezeKind(){
		switch (arg.getOrDefault("scenario", "").replace("freeze-", "")){
			case "endless": return "ENDLESS_TURNS";
			case "overflow": return "OVERFLOW";
			case "turn": return "STUCK_TURN";
			case "sprite": return "STUCK_SPRITE";
			default: return null;
		}
	}

	boolean freezing(){
		return freezeKind() != null && freezePhase > 0 && freezePhase < 9;
	}

	//the stop the scenario asked for is what it checks, not an error
	boolean expectedStop(Throwable t){
		//the game's loop may wrap it
		while (t != null && !(t instanceof com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch.Stopped)) t = t.getCause();
		if (!(t instanceof com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch.Stopped) || freezeKind() == null) return false;
		if (!((com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch.Stopped) t).kind.name().equals(freezeKind())) return false;
		if (!stopSeen) say("scenario freeze: the game stopped: " + t.getMessage());
		stopSeen = true;
		return true;
	}

	boolean freeze(Hero hero, String kind) throws Exception {
		switch (freezePhase){
			case 0:
				if (heroActions < 40) return false;
				lastAction = "save, then break the turns: " + kind;
				Dungeon.saveAll(); //the last normal save
				hero.lvl += 3; //played since then: only the moment it stopped has it
				freezeLvl = hero.lvl; freezeDepth = Dungeon.depth; freezeBranch = Dungeon.branch; freezeFrame = frame;
				com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevFreeze.valueOf(kind.toUpperCase(java.util.Locale.ENGLISH)).run();
				say("scenario freeze: " + kind + " on " + freezeDepth + "/" + freezeBranch + ", hero level " + freezeLvl);
				freezePhase = 1;
				return true;
			case 1:
				if (kind.equals("sprite") && stopSeen){
					if (com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch.tripped()){
						error("scenario", new IllegalStateException("a stuck sprite stopped the game"));
					} else {
						say("scenario freeze: the sprite was put right and the turns go on");
					}
					freezePhase = 9;
					return false;
				}
				if (frame - freezeFrame > 20000){
					error("scenario", new IllegalStateException("the game did not stop after " + kind));
					freezePhase = 9;
				}
				//the broken actor acts once the hero does: keep playing
				return false;
			case 3:
				if (hero.lvl == freezeLvl && Dungeon.depth == freezeDepth && Dungeon.branch == freezeBranch){
					say("scenario freeze: continued from the moment it stopped, hero level " + hero.lvl);
				} else {
					error("scenario", new IllegalStateException("continued at level " + hero.lvl + " on " + Dungeon.depth + "/"
							+ Dungeon.branch + ", expected level " + freezeLvl + " on " + freezeDepth + "/" + freezeBranch));
				}
				freezePhase = 9;
				return false;
			default:
				return false;
		}
	}

	//the title after a stop: the rescue question, then the error report question, then continue the run
	int freezeWait = 0;
	boolean freezeOutside(Scene s) throws Exception {
		if (freezeKind() == null || (freezePhase != 1 && freezePhase != 2)) return false;
		if (!(s instanceof TitleScene)) return false;
		if (++freezeWait % 30 != 0) return true;
		Window w = topWindow(s);
		if (w == null){
			if (freezePhase == 2){
				lastAction = "continue the run after the stop";
				GamesInProgress.curSlot = 1;
				InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
				Game.switchScene(InterlevelScene.class);
				freezePhase = 3;
			} else if (freezeWait > 600){
				error("scenario", new IllegalStateException("no question about the stopped run on the title"));
				freezePhase = 9;
			}
			return true;
		}
		String moment = com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(com.shatteredpixel.shatteredpixeldungeon.fork.report.Rescue.class, "moment");
		String no = com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(com.shatteredpixel.shatteredpixeldungeon.fork.report.ErrorReports.class, "no");
		List<Button> bs = new ArrayList<>();
		Layout.buttons(w, bs);
		Layout.check(w, w.getClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "") + " (title)");
		for (Button b : bs){
			String label = Layout.label(b);
			if (label.equals(moment) || label.equals(no)){
				shot("freeze-title-" + (label.equals(moment) ? "rescue" : "reports"));
				lastAction = "press " + label + " on the title";
				if (label.equals(moment)) freezePhase = 2;
				Method click = Button.class.getDeclaredMethod("onClick"); click.setAccessible(true); click.invoke(b);
				return true;
			}
		}
		say("scenario freeze: a window on the title without the expected buttons: " + w.getClass().getName());
		return true;
	}

	int phase = 0, geoHits = 0;
	boolean redoneInFlight = false;

	void near(Hero hero, int pos){
		//a player digs there with the pickaxe: the rock around it opens
		boolean open = false;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = pos + n;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c] && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c) == null) open = true;
		}
		if (!open){
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS4){
				int c = pos + n;
				if (c < 0 || c >= Dungeon.level.length() || Dungeon.level.passable[c] || com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c) != null) continue;
				int x = c % Dungeon.level.width(), y = c / Dungeon.level.width();
				if (x <= 0 || y <= 0 || x >= Dungeon.level.width() - 1 || y >= Dungeon.level.height() - 1) continue;
				com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c, com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_DECO);
				GameScene.updateMap(c);
				break;
			}
		}
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = pos + n;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c] && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c) == null){
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.appear(hero, c);
				Dungeon.level.occupyCell(hero);
				Dungeon.observe();
				GameScene.updateFog();
				return;
			}
		}
	}

	static boolean rocksFlying(){
		try {
			for (Mob m : Dungeon.level.mobs){
				if (m.sprite == null || m.sprite.parent == null) continue;
				for (Gizmo g : members(m.sprite.parent)) if (g instanceof MissileSprite && g.exists) return true;
				return false;
			}
		} catch (Exception busy) {}
		return false;
	}

	//scenario=mine: the blacksmith's gnoll quest, straight to the mine, and the geomancer killed by the hero
	boolean scenario(Hero hero) throws Exception {
		String sc = arg.getOrDefault("scenario", "");
		if (sc.startsWith("freeze-")) return freeze(hero, sc.substring(7));
		if (!"mine".equals(arg.get("scenario"))) return false;
		Class<?> q = Class.forName("com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith$Quest");
		if (phase == 0){
			for (String f : new String[]{"spawned", "given", "started"}){ Field x = q.getDeclaredField(f); x.setAccessible(true); x.set(null, true); }
			Field t = q.getDeclaredField("type"); t.setAccessible(true); t.set(null, 2);
			new com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe().identify().collect();
			phase = 1;
			lastAction = "go to the mine";
			say("scenario mine: to depth " + arg.getOrDefault("mineDepth", "12") + " branch 1");
			Class.forName("com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevMenu").getMethod("goToDepth", int.class, int.class)
					.invoke(null, Integer.parseInt(arg.getOrDefault("mineDepth", "12")), 1);
			return true;
		}
		if (phase == 1){
			if (Dungeon.branch != 1) return true;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer g = null;
			for (Mob m : Dungeon.level.mobs) if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer) g = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer) m;
			if (g == null || !g.isAlive()){
				say("scenario mine: geomancer " + (g == null ? "gone" : "dead") + " after " + geoHits + " taps");
				shot("geomancer-dead");
				phase = 2;
				return false;
			}
			if (geoHits % 100 == 0){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff a = g.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.RockArmor.class);
				say("geomancer at " + g.pos + " hp " + g.HP + "/" + g.HT + " state " + g.state.getClass().getSimpleName() + " armor " + (a == null ? 0 : ((com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff) a).shielding())
						+ " sapper " + g.hasSapper() + " hero at " + hero.pos + " dist " + Dungeon.level.distance(hero.pos, g.pos) + " paralysed " + hero.paralysed + " invuln " + g.isInvulnerable(hero.getClass()));
			}
			for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b : hero.buffs()) if (b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis) b.detach();
			//its sappers keep it safe: they go first, as a player would have to
			Mob target = g;
			if (g.hasSapper()){
				for (Mob m : Dungeon.level.mobs){
					if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper && m.isAlive()) { target = m; break; }
				}
			}
			if (target != g){
				if (Dungeon.level.distance(hero.pos, target.pos) > 1) near(hero, target.pos);
				geoHits++;
				lastAction = "attack a sapper (" + geoHits + ")";
				GameScene.handleCell(target.pos);
				return true;
			}
			//varied=1: a real fight also has items, skills and orders, and the hero steps back
			if ("1".equals(arg.get("varied")) && geoHits > 3 && rnd.nextInt(3) == 0){
				int r = rnd.nextInt(10);
				if (r < 4) useItem(hero);
				else if (r < 7) useSkill(hero);
				else { lastAction = "walk away from the geomancer"; GameScene.handleCell(randomPassable(hero)); }
				geoHits++;
				return true;
			}
			if (Dungeon.level.distance(hero.pos, g.pos) > 1) near(hero, g.pos);
			geoHits++;
			lastAction = "attack the geomancer (" + geoHits + ")";
			GameScene.handleCell(g.pos);
			if (geoHits > 1500){ error("scenario", new IllegalStateException("the geomancer did not die after 1500 taps")); phase = 2; }
			return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- items to try

	void handOut(Hero hero){
		if (arg.getOrDefault("items", "all").equals("none")) return;
		if (pool == null) pool = Items.pool();
		int per = Integer.parseInt(arg.getOrDefault("perHandout", "14"));
		int n = 0;
		while (n < per && handedOut < pool.size()){
			Class<? extends Item> c = pool.get(handedOut++);
			try {
				Item it = c.getDeclaredConstructor().newInstance();
				it.identify();
				if (!it.collect(hero.belongings.backpack)) Dungeon.level.drop(it, hero.pos);
				n++;
			} catch (Throwable t){
				error("handing out " + c.getSimpleName() + " (the game's own collect)", t);
			}
		}
		if (handedOut >= pool.size() && rnd.nextInt(3) == 0) handedOut = 0; //round again
	}

	// ---------------------------------------------------------------- pictures

	static int shots = 0;
	static void shot(String name){
		if (shots > Integer.parseInt(arg.getOrDefault("maxShots", "400"))) return;
		try {
			int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
			Pixmap p = Pixmap.createFromFrameBuffer(0, 0, w, h);
			//the frame buffer is upside down
			Pixmap f = new Pixmap(w, h, Pixmap.Format.RGBA8888);
			for (int y = 0; y < h; y++) f.drawPixmap(p, 0, y, 0, h - 1 - y, w, 1);
			String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
			PixmapIO.writePNG(new Lwjgl3FileHandle(new File(out, "shots/" + String.format("%03d", shots++) + "-" + safe + ".png"), Files.FileType.Absolute), f);
			p.dispose(); f.dispose();
		} catch (Throwable t){
			say("no picture: " + t);
		}
	}
}
