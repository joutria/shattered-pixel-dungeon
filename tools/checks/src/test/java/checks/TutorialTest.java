package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.ai.BeastCall;
import com.shatteredpixel.shatteredpixeldungeon.fork.ai.MobTraits;
import com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevCunning;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.ForkQuests;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.Tutorial;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * The tutorial's enemies: none is cunning, so none dodges the fire it teaches or calls others in from the rooms
 * ahead (which once happened behind a shut gate). The statue's room, played with real taps, is the bot's
 * mode=tutorial (tools/bot).
 */
public class TutorialTest extends Check {

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
	}

	@Before
	public void allOn(){
		for (ForkSettings.Feature f : ForkSettings.Feature.values()) ForkSettings.set(f, true);
	}

	//a new run made the way "Tutorial" > "from the start" makes it
	private static void run( long seed, int floor ) throws Exception {
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = seed;
		Dungeon.customSeedText = "";
		Mob.clearHeldAllies();
		Headless.seedRandom(seed);
		Field picked = Tutorial.class.getDeclaredField("picked");
		picked.setAccessible(true);
		picked.set(null, floor);
		Dungeon.init();
		Assert.assertTrue("the run isn't a tutorial", Tutorial.in());
	}

	private static Level floor( int floor ){
		Dungeon.depth = floor;
		Level level = Dungeon.level = Dungeon.newLevel();
		Dungeon.hero.pos = level.entrance();
		return level;
	}

	//what is on both floors, and as many new rats and gnolls (the jailers) as it takes to meet cunning ones elsewhere
	private static List<Mob> enemies( Level level ){
		List<Mob> list = new ArrayList<>(level.mobs);
		for (int i = 0; i < 100; i++){
			list.add(new Rat());
			list.add(new Gnoll());
		}
		list.removeIf(m -> m.alignment != Char.Alignment.ENEMY);
		return list;
	}

	@Test
	public void noEnemyIsCunning() throws Exception {
		for (int floor = 1; floor <= Tutorial.FLOORS; floor++){
			run(500 + floor, floor);
			Level level = floor(floor);
			for (Mob m : enemies(level)){
				Assert.assertFalse("floor " + floor + " of the tutorial: a cunning " + m.name(), MobTraits.isCunning(m));
			}
		}
	}

	@Test
	public void nobodyCallsForHelp() throws Exception {
		for (int floor = 1; floor <= Tutorial.FLOORS; floor++){
			run(600 + floor, floor);
			Level level = floor(floor);
			for (Mob m : new ArrayList<>(level.mobs)){
				if (m.alignment != Char.Alignment.ENEMY) continue;
				//even one forced from the developer menu
				Buff.affect(m, DevCunning.class);
				int before = level.mobs.size();
				m.HP = Math.max(1, m.HT / 5);
				BeastCall.afterDamage(m);
				Assert.assertEquals("floor " + floor + " of the tutorial: a hurt " + m.name() + " called for help",
						before, level.mobs.size());
			}
		}
	}

	//so that the check above can fail: the same rat, badly hurt on floor 1 of a real run, does call
	@Test
	public void aRealRunStillHasThem() throws Exception {
		run(700, 1);
		Dungeon.branch = 0;
		Level level = floor(1);
		Rat rat = new Rat();
		for (int c = 0; c < level.length(); c++){
			if (level.passable[c] && level.distance(c, Dungeon.hero.pos) > 3 && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c) == null){
				rat.pos = c;
				break;
			}
		}
		level.mobs.add(rat);
		Buff.affect(rat, DevCunning.class);
		Assert.assertTrue("a rat forced cunning outside the tutorial isn't cunning", MobTraits.isCunning(rat));
		rat.HP = 1;
		try {
			BeastCall.afterDamage(rat);
		} catch (NullPointerException noScreen){
			//it got as far as stopping the hero, which needs the screen this check doesn't have
		}
		Assert.assertEquals("a cunning rat badly hurt outside the tutorial called nobody",
				1, ForkQuests.get("beast_call_0_1"));
	}
}
