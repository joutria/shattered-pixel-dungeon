package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkHooks;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.RunLog;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Group;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The killswitch (fork/report/Killswitch): turns that never let time move on, overflows, a turn that never ends and
 * a sprite that never arrives are each forced here on an actor thread like the game's. Each must be stopped, reported,
 * and leave the last normal save untouched with a copy of the moment beside it that the title screen can put back.
 */
public class KillswitchTest extends Check {

	private static final String PKG = "com.shatteredpixel.shatteredpixeldungeon.fork.report.";

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
		set("Killswitch", "SAME_TIME_ACTS", 2000);
		set("Killswitch", "TURN_MS", 1500L);
		set("Killswitch", "SPRITE_MS", 1000L);
		set("Killswitch", "TICK_MS", 50L);
		set("Killswitch", "FRESH_MS", 60_000L);
		set("Killswitch", "inRun", (BooleanSupplier) () -> true);
		//turns only run while no scene is being switched, and the headless game never draws its first scene
		Field reset = Game.class.getDeclaredField("requestedReset");
		reset.setAccessible(true);
		reset.set(Game.instance, false);
	}

	@Before
	public void newRun() throws Exception {
		call("Killswitch", "reset");
		call("Rescue", "forget");
		for (String name : reports()) FileUtils.deleteFile("fork_errors/" + name);
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = 4242;
		Dungeon.customSeedText = "";
		Mob.clearHeldAllies();
		Headless.seedRandom(4242);
		Dungeon.init();
		Dungeon.depth = 1;
		Dungeon.branch = 0;
		Level level = Dungeon.newLevel();
		Dungeon.switchLevel(level, level.entrance());
		Dungeon.saveAll();
		Assert.assertTrue("the run was not saved", GamesInProgress.gameExists(1));
		//only the actors of each case act
		Actor.clear();
		Actor.keepActorThreadAlive = true;
	}

	@After
	public void stopTurns(){
		Actor.keepActorThreadAlive = false;
	}

	// ---- the cases ----

	@Test
	public void endlessTurnsStopAndKeepTheRun() throws Exception {
		byte[] good = slotFiles();
		int before = Dungeon.hero.lvl;
		Dungeon.hero.lvl = 17; //played since the last normal save
		Actor.add(new Spinner());
		Thread turns = actorThread(0);
		turns.join(20_000);
		Assert.assertFalse("the endless turns were not stopped", turns.isAlive());
		stopped("ENDLESS_TURNS", "Spinner");

		//nothing saves over the last normal save any more
		Dungeon.hero.lvl = 23;
		Dungeon.saveAll();
		Assert.assertArrayEquals("a save went over the last normal save after the stop", good, slotFiles());

		//the moment it stopped is kept apart and can be put back, and the normal save is still there after it
		Bundle info = pending();
		Assert.assertNotNull("no copy of the run was kept", info);
		Assert.assertTrue("the moment it stopped was not kept", info.getBoolean("moment"));
		Assert.assertTrue((Boolean) call("Rescue", "restore", true));
		Dungeon.loadGame(1);
		Assert.assertEquals("the moment put back is not the one that stopped", 17, Dungeon.hero.lvl);
		Assert.assertNull("the question is asked again after it was answered", pending());
		Assert.assertTrue((Boolean) call("Rescue", "restore", false));
		Assert.assertArrayEquals("the last normal save did not come back as it was", good, slotFiles());
		Dungeon.loadGame(1);
		Assert.assertEquals("the last normal save did not come back as it was", before, Dungeon.hero.lvl);
		Assert.assertNull("the copies stay after the normal save was chosen", call("Rescue", "info"));
	}

	@Test
	public void overflowsStopAndKeepTheRun() throws Exception {
		Actor.add(new Recursive());
		Thread turns = actorThread(256 * 1024);
		turns.join(20_000);
		Assert.assertFalse("the overflow was not stopped", turns.isAlive());
		String report = stopped("OVERFLOW", "StackOverflowError");
		Assert.assertTrue("an overflow's report should name its turn and say how often the calls repeat:\n" + report, report.contains(" repeat ") && report.contains("Recursive"));
		Assert.assertTrue("no copy of the run was kept", pending() != null);
	}

	@Test
	public void aTurnThatNeverEndsIsStopped() throws Exception {
		byte[] good = slotFiles();
		Busy busy = new Busy();
		Actor.add(busy);
		Thread turns = actorThread(0);
		Killswitch.startWatchdog();
		long end = System.currentTimeMillis() + 20_000;
		while (!Killswitch.tripped() && System.currentTimeMillis() < end){
			drawFrame();
			Thread.sleep(20);
		}
		busy.release = true;
		turns.interrupt();
		turns.join(5_000);
		Thread.sleep(200); //the report is written on a thread of its own
		stopped("STUCK_TURN", "Busy");
		Dungeon.saveAll();
		Assert.assertArrayEquals("a save went over the last normal save after the stop", good, slotFiles());
		Assert.assertNotNull("no copy of the run was kept", pending());
	}

	@Test
	public void aSpriteThatNeverArrivesIsPutRight() throws Exception {
		Walker walker = new Walker();
		walker.sprite = new CharSprite();
		walker.sprite.isMoving = true;
		Actor.add(walker);
		Thread turns = actorThread(0);
		Killswitch.startWatchdog();
		long end = System.currentTimeMillis() + 20_000;
		while (!walker.acted && System.currentTimeMillis() < end){
			drawFrame();
			Thread.sleep(20);
		}
		Assert.assertTrue("the turns still wait for the sprite", walker.acted);
		Assert.assertFalse("a sprite that was put right must not stop the game", Killswitch.tripped());
		turns.interrupt();
		turns.join(5_000);
		Assert.assertEquals("the sprite should be reported, nothing else", 1, Headless.reported.size());
		Headless.reported.clear();
		Assert.assertTrue("no report of the sprite", read(reports().get(0)).contains("STUCK_SPRITE"));
		Assert.assertNull("nothing had to be rescued", pending());
	}

	@Test
	public void aFrameThatNeverEndsClosesTheGame() throws Exception {
		set("Killswitch", "FRAME_MS", 1000L);
		byte[] good = slotFiles();
		final Throwable[] closed = new Throwable[1];
		Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((t, e) -> closed[0] = e);
		try {
			Killswitch.startWatchdog();
			//in the background the game draws nothing, and that is no freeze
			drawFrame();
			ForkHooks.appPaused(true);
			ForkHooks.frameStarted();
			Thread.sleep(2500);
			Assert.assertFalse("a game in the background was stopped", Killswitch.tripped());
			ForkHooks.appPaused(false);
			drawFrame();
			//a frame that starts and never ends
			ForkHooks.frameStarted();
			long end = System.currentTimeMillis() + 20_000;
			while (closed[0] == null && System.currentTimeMillis() < end) Thread.sleep(50);
			ForkHooks.frameEnded();
		} finally {
			Thread.setDefaultUncaughtExceptionHandler(before);
			set("Killswitch", "FRAME_MS", 45_000L);
		}
		Assert.assertTrue("the frozen screen was not handed to the crash screen: " + closed[0],
				closed[0] instanceof Killswitch.Stopped);
		stopped("STUCK_SCREEN", "did not end");
		Dungeon.saveAll();
		Assert.assertArrayEquals("a save went over the last normal save after the stop", good, slotFiles());
		Assert.assertNotNull("no copy of the run was kept", pending());
	}

	@Test
	public void reportsAreKeptOnceAndFitTheRules() throws Exception {
		Method add = Class.forName(PKG + "ErrorReports").getDeclaredMethod("add", String.class);
		add.setAccessible(true);
		Method report = Class.forName(PKG + "ErrorReports").getDeclaredMethod("report", Killswitch.Kind.class, Throwable.class);
		report.setAccessible(true);
		String one = (String) report.invoke(null, Killswitch.Kind.OVERFLOW, new StackOverflowError());
		Assert.assertTrue("the rules only let in texts that start this way: " + one.split("\n")[0],
				one.startsWith("CPD-ERR 1 | v"));
		add.invoke(null, one);
		add.invoke(null, one);
		Assert.assertEquals("every stop is a report, the same one twice too", 2, reports().size());
		for (int i = 0; i < 12; i++){
			add.invoke(null, (String) report.invoke(null, Killswitch.Kind.ENDLESS_TURNS, new Killswitch.Stopped(
					Killswitch.Kind.ENDLESS_TURNS, "case " + i)));
			Thread.sleep(2);
		}
		Assert.assertEquals("only the newest reports are kept", 10, reports().size());

		Method json = Class.forName(PKG + "Firebase").getDeclaredMethod("json", String.class, String.class,
				String.class, int.class, String.class, String.class);
		json.setAccessible(true);
		String body = (String) json.invoke(null, "reports", "rgates", "CPD-ERR 1 | v2 \"quoted\"\nñ", 8000, "0123456789abcdef", "r2");
		Assert.assertEquals("{\"reports/0123456789abcdef\":{\"log\":\"CPD-ERR 1 | v2 \\\"quoted\\\"\\u000a\\u00f1\",\"gate\":\"r2\","
				+ "\"at\":{\".sv\":\"timestamp\"}},\"rgates/r2\":{\"run\":\"0123456789abcdef\",\"at\":{\".sv\":\"timestamp\"}}}", body);
	}

	@Test
	public void everyCrashErrorMessageAndCaughtErrorIsReported() throws Exception {
		Class<?> reports = Class.forName(PKG + "ErrorReports");
		call("ErrorReports", "crashed", new IllegalStateException("crash one"));
		call("ErrorReports", "crashed", new IllegalStateException("crash one"));
		Assert.assertEquals("every crash screen is a report, even the same one twice", 2, reports().size());
		for (int i = 0; i < 2; i++){
			reports.getMethod("caught", Throwable.class).invoke(null, new NullPointerException("caught one"));
		}
		Assert.assertEquals("an error caught again and again is one report", 3, reports().size());
		reports.getMethod("caught", Throwable.class).invoke(null, new Killswitch.Stopped(Killswitch.Kind.OVERFLOW, "x"));
		Assert.assertEquals("a stop is reported by the killswitch itself, not again as caught", 3, reports().size());
		reports.getMethod("shown", String.class).invoke(null, "The save could not be loaded");
		List<String> names = reports();
		Assert.assertEquals(4, names.size());
		String[] kinds = {"CRASH", "CRASH", "CAUGHT", "SHOWN"};
		for (int i = 0; i < 4; i++){
			String r = read(names.get(i));
			Assert.assertTrue("report " + i + " should be " + kinds[i] + ":\n" + r, r.startsWith("CPD-ERR 1 | v") && r.split("\n")[0].endsWith(kinds[i]));
		}
		Assert.assertTrue(read(names.get(3)).contains("shown: The save could not be loaded"));
	}

	@Test
	public void aDeathSaysHowTheRunEnded() throws Exception {
		Level level = Dungeon.level;
		Dungeon.hero.pos = level.entrance();
		//a boss next to the hero that was never hurt, and an enemy buried in the rock
		Goo goo = new Goo();
		for (int n : PathFinder.NEIGHBOURS8){
			int c = Dungeon.hero.pos + n;
			if (level.passable[c]){ goo.pos = c; break; }
		}
		level.mobs.add(goo);
		Rat rat = new Rat();
		for (int c = 0; c < level.length() && rat.pos <= 0; c++){
			boolean buried = !level.passable[c] && !level.avoid[c];
			for (int n : PathFinder.NEIGHBOURS8){
				int x = c + n;
				if (x < 0 || x >= level.length() || level.passable[x] || level.avoid[x]) buried = false;
			}
			if (buried) rat.pos = c;
		}
		level.mobs.add(rat);
		Statistics.duration += 150;
		RunLog.errorReported(new NullPointerException("in the last turns"));
		RunLog.finished(false, goo);
		String log = RunLog.runs().get(0);
		for (String part : new String[]{"CPD-LOG 1 | v", "killed by Goo", "\nended: F", "bosses Goo", "out of reach: Rat\n",
				"errors: 1: NullPointerException", "suspicious: ", "Goo never hurt", "error in the last 50 turns", "\nlast: "}){
			Assert.assertTrue("the run log should say \"" + part + "\":\n" + log, log.contains(part));
		}
		//only the enemy buried in the rock: rooms behind doors a player can open are within reach
	}

	//the freeze the play bot found at Yog (v2.7.5): a turn marking a cell took the cells' lock and then the group's,
	//while the frame takes the group's and then the cells'. Both waited for each other forever
	@Test
	public void markingACellWhileAFrameRunsNeverFreezes() throws Exception {
		Field sceneField = GameScene.class.getDeclaredField("scene");
		sceneField.setAccessible(true);
		Field groupField = GameScene.class.getDeclaredField("targetedCells");
		groupField.setAccessible(true);
		GameScene scene = new GameScene();
		final Group group = new Group();
		groupField.set(scene, group);
		sceneField.set(null, scene);
		try {
			//a mark whose time is up: the frame takes it away, under the cells' lock
			final TargetedCell old = new TargetedCell();
			old.pos = 5;
			old.time = -1;
			group.add(old);
			TargetedCell.cells.put(5, old);
			final java.util.concurrent.CountDownLatch inFrame = new java.util.concurrent.CountDownLatch(1);
			Thread frame = new Thread(() -> {
				synchronized (group){
					inFrame.countDown();
					try { Thread.sleep(300); } catch (InterruptedException e){ return; }
					old.update();
				}
			}, "test frame");
			Thread turn = new Thread(() -> {
				try { inFrame.await(); } catch (InterruptedException e){ return; }
				GameScene.targetedCell(Dungeon.level.entrance(), 1);
			}, "test turn");
			frame.setDaemon(true);
			turn.setDaemon(true);
			frame.start();
			turn.start();
			frame.join(5_000);
			turn.join(5_000);
			Assert.assertFalse("the frame and the turn wait for each other forever", frame.isAlive() || turn.isAlive());
			Assert.assertNotNull("the cell was not marked", TargetedCell.cells.get(Dungeon.level.entrance()));
		} finally {
			sceneField.set(null, null);
			TargetedCell.cells.clear();
		}
	}

	// ---- actors that break the turns ----

	//acts without ever spending time
	private static class Spinner extends Actor {
		{ actPriority = VFX_PRIO; }
		@Override
		protected boolean act(){
			return true;
		}
	}

	//calls itself until the stack is full
	private static class Recursive extends Actor {
		{ actPriority = VFX_PRIO; }
		@Override
		protected boolean act(){
			return deeper(0) > 0;
		}
		private int deeper( int n ){
			return deeper(n + 1) + 1;
		}
	}

	//one turn that doesn't end until the test lets it
	private static class Busy extends Actor {
		{ actPriority = VFX_PRIO; }
		volatile boolean release;
		@Override
		protected boolean act(){
			long spin = 0;
			while (!release) spin++;
			spend(1);
			keepActorThreadAlive = false;
			return spin < 0;
		}
	}

	//its sprite never finishes moving
	private static class Walker extends Char {
		{ actPriority = VFX_PRIO; }
		volatile boolean acted;
		@Override
		protected boolean act(){
			acted = true;
			spend(1);
			keepActorThreadAlive = false;
			return false;
		}
	}

	// ---- helpers ----

	//the same as GameScene's actor thread
	private static Thread actorThread( long stack ){
		Thread t = new Thread(null, () -> {
			try {
				Actor.process();
			} catch (Error e){
				if (!ForkHooks.actorThreadStopped(e)) throw e;
			}
		}, "test actor thread", stack);
		t.setDaemon(true);
		t.start();
		return t;
	}

	private static void drawFrame(){
		ForkHooks.frameStarted();
		ForkHooks.frameEnded();
	}

	//checks the stop and its report, then forgets what the game reported, as it was expected
	private static String stopped( String kind, String mentions ){
		Assert.assertTrue("the game was not stopped (" + kind + ")", Killswitch.tripped());
		Assert.assertFalse("the stop was not reported to the game's log", Headless.reported.isEmpty());
		Headless.reported.clear();
		List<String> names = reports();
		Assert.assertEquals("one report was expected", 1, names.size());
		String report = read(names.get(0));
		Assert.assertTrue("the report doesn't say what stopped:\n" + report, report.split("\n")[0].endsWith(kind));
		Assert.assertTrue("the report doesn't name " + mentions + ":\n" + report, report.contains(mentions));
		Assert.assertTrue("the report doesn't say where in the run it was:\n" + report, report.contains("Floor: "));
		return report;
	}

	private static byte[] slotFiles(){
		byte[] game = FileUtils.getFileHandle(GamesInProgress.gameFile(1)).readBytes();
		byte[] floor = FileUtils.getFileHandle(GamesInProgress.depthFile(1, 1, 0)).readBytes();
		byte[] both = Arrays.copyOf(game, game.length + floor.length);
		System.arraycopy(floor, 0, both, game.length, floor.length);
		return both;
	}

	private static Bundle pending() throws Exception {
		return (Bundle) call("Rescue", "pending");
	}

	@SuppressWarnings("unchecked")
	private static List<String> reports() {
		try {
			return (ArrayList<String>) call("ErrorReports", "waiting");
		} catch (Exception e){
			throw new AssertionError(e);
		}
	}

	private static String read( String name ){
		return FileUtils.getFileHandle("fork_errors/" + name).readString("UTF-8");
	}

	private static Object call( String cls, String method, Object... args ) throws Exception {
		for (Method m : Class.forName(PKG + cls).getDeclaredMethods()){
			if (m.getName().equals(method) && m.getParameterCount() == args.length){
				m.setAccessible(true);
				return m.invoke(null, args);
			}
		}
		throw new NoSuchMethodException(cls + "." + method);
	}

	private static void set( String cls, String field, Object value ) throws Exception {
		Field f = Class.forName(PKG + cls).getDeclaredField(field);
		f.setAccessible(true);
		f.set(null, value);
	}
}
