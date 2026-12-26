package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Nothing of one run may reach the next. The game keeps a lot in static fields, and a phone keeps the app open
 * between runs, so a counter that is not put back carries over: the New Stem's healing count and the unique
 * weapons' power did (v1.10.5, v2.1.1). This finds every static field of the fork's code that the game changes
 * while playing, gives it a value no run would leave, and starts a new run, and then continues a saved one: what
 * still has that value was not put back. Fields that are meant to outlive a run are named in OUTLIVE.
 *
 * Only numbers, text, true/false and enum values are marked. Static lists and maps, and fields that hold an object
 * (an item, a floor, a mob), are not: putting a stranger in them breaks the code that reads them.
 */
public class NewRunTest extends Check {

	private static final String FORK = "com/shatteredpixel/shatteredpixeldungeon/fork/";

	//looked at one by one (v2.7): none of these carries anything of a run into the next. A new static field
	//that the game writes fails this check until someone decides the same for it
	private static final Set<String> OUTLIVE = new HashSet<>(Arrays.asList(
			//set and put back within one action, so they are back at rest before a run can end
			"fork.ai.HazardAI.ignoreHazards", "fork.allies.AllySkills.quiet", "fork.classes.time.Hours.striking",
			"fork.hero.CombatStyle.extra", "fork.nods.RaceMark.look", "fork.oaths.Oaths.shieldBefore",
			"fork.workshop.WorkshopMobs$Wolf.howling", "fork.zones.LavaWalk.dryOnly",
			//put back each time a floor is made, before anything reads them
			"fork.ForkWorld.late", "fork.underground.UndergroundRooms.madeOn",
			//keyed to the run's seed and floor, so another run never matches them
			"fork.living.FloorWeather.warned",
			//meant to reach the next run: the heirloom left by the last hero
			"fork.fate.Heirloom.pending", "fork.fate.Heirloom.HEIR_DEPTH",
			//chosen on the hero screen for the run about to be made, and put back when it is made
			"fork.rush.Rush.picked", "fork.rush.Comeback.chosen", "fork.tutorial.Tutorial.picked", "fork.workshop.Workshop.picked",
			//a scroll waiting in a window: kept in the save, and given back or dropped when a run starts
			"fork.quests.PendingUse.cast",
			//the app's, not a run's: menus, windows, the title screen, the dev menu, badges, updates and sending
			"fork.ForkChanges.label", "fork.WndForkSettings.changed", "fork.badges.BadgeSky.at", "fork.badges.BadgeSky.count",
			"fork.badges.BadgeSky.last", "fork.badges.ForkBadges.wait", "fork.dev.DevCatalog.cachedLang",
			"fork.dev.WndDevMobs.forceCunning", "fork.dev.WndDevSearch.kind", "fork.dev.WndDevSearch.query",
			"fork.dev.WndDevSearch.topic", "fork.hero.PressureBar.barWidth", "fork.journal.NotesView.page",
			"fork.report.RunLogSender.sending", "fork.report.ErrorReports.sending", "fork.report.ErrorReports.added", "fork.ui.ForkGuide.current", "fork.ui.InterfaceStyle.current",
			"fork.ui.TitleScenery.clock", "fork.ui.TitleScenery.daysGone", "fork.ui.TitleScenery.place",
			"fork.update.ForkUpdateBar.announcedBuild"));

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
	}

	@Test
	public void aNewRunStartsClean() throws Exception {
		run(1, 1000);
		List<Field> fields = changedWhilePlaying();
		Map<Field, Object> dirty = dirty(fields);
		run(2, 2000);
		finish("a new run", fields, dirty);
	}

	@Test
	public void continuingARunBringsNothingFromAnother() throws Exception {
		run(1, 1000);
		save();
		run(2, 2000);
		List<Field> fields = changedWhilePlaying();
		Map<Field, Object> dirty = dirty(fields);
		GamesInProgress.curSlot = 1;
		Dungeon.hero = null;
		Dungeon.level = null;
		Mob.clearHeldAllies();
		Dungeon.loadGame(1);
		Level level = Dungeon.loadLevel(1);
		Dungeon.switchLevel(level, Dungeon.hero.pos);
		finish("continuing another run", fields, dirty);
	}

	private static void run( int slot, long seed ) throws Exception {
		GamesInProgress.curSlot = slot;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = seed;
		Dungeon.customSeedText = "";
		Mob.clearHeldAllies();
		Headless.seedRandom(seed);
		Dungeon.init();
		Level level = Dungeon.newLevel();
		Dungeon.switchLevel(level, level.entrance());
	}

	private static void save() throws Exception {
		Dungeon.saveAll();
	}

	/** Static fields of the fork's classes that some code other than the class's own set-up writes or fills. */
	private static List<Field> changedWhilePlaying() throws Exception {
		Path root = Paths.get(System.getProperty("checks.classes"));
		List<Path> files;
		try (Stream<Path> all = Files.walk(root.resolve(FORK))){
			files = all.filter(f -> f.toString().endsWith(".class")).sorted().collect(Collectors.toList());
		}
		Set<String> written = new TreeSet<>();
		for (Path f : files){
			ClassNode node = new ClassNode();
			new ClassReader(Files.readAllBytes(f)).accept(node, ClassReader.SKIP_FRAMES);
			for (MethodNode m : node.methods){
				if (m.name.equals("<clinit>")) continue;
				for (AbstractInsnNode insn : m.instructions){
					if (!(insn instanceof FieldInsnNode)) continue;
					FieldInsnNode fi = (FieldInsnNode) insn;
					if (!fi.owner.startsWith(FORK)) continue;
					if (insn.getOpcode() == Opcodes.PUTSTATIC) written.add(fi.owner + "." + fi.name);
				}
			}
		}
		List<Field> result = new ArrayList<>();
		for (String w : written){
			int dot = w.lastIndexOf('.');
			Class<?> c;
			try {
				c = Class.forName(w.substring(0, dot).replace('/', '.'), true, NewRunTest.class.getClassLoader());
			} catch (Throwable t){
				continue;
			}
			Field f;
			try {
				f = c.getDeclaredField(w.substring(dot + 1));
			} catch (NoSuchFieldException e){
				continue; //inherited
			}
			if (!Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
			Class<?> t = f.getType();
			if (Modifier.isFinal(f.getModifiers())) continue;
			if (!t.isPrimitive() && t != String.class && !Number.class.isAssignableFrom(t) && t != Boolean.class && !t.isEnum()) continue;
			f.setAccessible(true);
			result.add(f);
		}
		return result;
	}

	/** Gives each field a value no run leaves there. */
		private static Map<Field, Object> dirty( List<Field> fields ) throws Exception {
		Map<Field, Object> marks = new LinkedHashMap<>();
		for (Field f : fields){
			Class<?> t = f.getType();
			Object mark;
			if (t == int.class || t == Integer.class) mark = -777_777;
			else if (t == long.class || t == Long.class) mark = -777_777L;
			else if (t == float.class || t == Float.class) mark = -777.7f;
			else if (t == double.class || t == Double.class) mark = -777.7;
			else if (t == short.class || t == Short.class) mark = (short) -7777;
			else if (t == byte.class || t == Byte.class) mark = (byte) -77;
			else if (t == boolean.class || t == Boolean.class) mark = !Boolean.TRUE.equals(f.get(null));
			else if (t == String.class) mark = "a value from another run";
			else if (t.isEnum()){
				Object[] all = t.getEnumConstants();
				Object now = f.get(null);
				mark = all.length < 2 ? null : (all[0] == now ? all[1] : all[0]);
				if (mark == null) continue;
			} else continue; //lists and maps: see the class comment
			if (t == boolean.class && (boolean) mark == f.getBoolean(null)) continue;
			f.set(null, mark);
			marks.put(f, mark);
		}
		return marks;
	}

	private static void finish( String when, List<Field> fields, Map<Field, Object> marks ) throws Exception {
		List<String> kept = new ArrayList<>();
		for (Map.Entry<Field, Object> e : marks.entrySet()){
			Field f = e.getKey();
			String name = f.getDeclaringClass().getName().replace("com.shatteredpixel.shatteredpixeldungeon.", "") + "." + f.getName();
			Object now = f.get(null);
			boolean still = e.getValue().equals(now);
			if (still && !OUTLIVE.contains(name)) kept.add(name + " (" + f.getType().getSimpleName() + ")");
		}
		System.out.println(when + ": " + fields.size() + " static fields that change while playing, " + marks.size() + " marked, " + kept.size() + " kept the mark");
		for (String k : kept) System.out.println("  kept: " + k);
		Assert.assertTrue("found too few fields to mean anything", marks.size() > 50);
		if (!kept.isEmpty()) Assert.fail(kept.size() + " static field(s) still hold a value from another run after " + when
				+ ". Put them back in ForkHooks.resetRun / resetQuests or keep them in the save, or, if they belong to the app"
				+ " and not to a run, add them to OUTLIVE:\n  " + String.join("\n  ", kept));
	}
}
