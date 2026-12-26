package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.Placement;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.JarOfSouls;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs.Lich;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DiamondKnight;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.DwarfGeneral;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.RivalBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.Comeback;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.Rush;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.RushLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.GameSettings;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;

/** The boss rush: what a boss puts on the floor, and has to be broken to win, must be in the arena with it. */
public class RushTest extends Check {

	private static final int TRIES = 25; //where things land is up to luck: about one in three used to land in the camp

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
	}

	//a fight that has just begun: the hero has stepped through the door
	private static <T extends Mob> T fight( Class<T> boss, int seed ) throws Exception {
		for (ForkSettings.Feature f : ForkSettings.Feature.values()) ForkSettings.set(f, true);
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = 1000 + seed;
		Dungeon.customSeedText = "";
		Mob.clearHeldAllies();
		Headless.seedRandom(1000 + seed);
		Rush.picked = true;
		Dungeon.init();
		for (int stage = 1; stage <= Rush.COUNT; stage++){
			Dungeon.depth = Rush.depth(stage);
			Dungeon.level = null;
			Dungeon.switchLevel(Dungeon.newLevel(), -1);
			int door = Dungeon.level.width()/2 + 22*Dungeon.level.width();
			Dungeon.hero.pos = door;
			try {
				Dungeon.level.occupyCell(Dungeon.hero);
			} catch (NullPointerException noSprite){
				//bosses are drawn when they notice the hero, which needs a screen; by then they are on the floor
			}
			for (Mob m : Dungeon.level.mobs){
				if (!boss.isInstance(m)) continue;
				if (m instanceof RivalBoss) seen((RivalBoss) m);
				return boss.cast(m);
			}
		}
		throw new AssertionError("no fight against " + boss.getSimpleName());
	}

	//what a rival does the first time it sees the hero, right after the drawing
	private static void seen( RivalBoss rival ) throws Exception {
		java.lang.reflect.Method first = RivalBoss.class.getDeclaredMethod("firstSeen");
		first.setAccessible(true);
		first.invoke(rival);
	}

	private static int inArena( Class<? extends Mob> what ){
		int n = 0;
		for (Mob m : Dungeon.level.mobs){
			if (!what.isInstance(m)) continue;
			n++;
			Assert.assertFalse(m.getClass().getSimpleName() + " in the camp, at " + m.pos, RushLevel.inCamp(Dungeon.level, m.pos));
			Assert.assertTrue(m.getClass().getSimpleName() + " out of reach", Placement.reachable(Dungeon.level)[m.pos]);
		}
		return n;
	}

	@Test
	public void theBannerIsInTheArena() throws Exception {
		for (int i = 0; i < TRIES; i++){
			fight(DwarfGeneral.class, i);
			Assert.assertEquals("banners", 1, inArena(DwarfGeneral.Banner.class));
		}
	}

	@Test
	public void theKnightsCrystalsAndPortalAreInTheArena() throws Exception {
		for (int i = 0; i < TRIES; i++){
			DiamondKnight knight = fight(DiamondKnight.class, i);
			knight.damage(knight.HT*2/5, Dungeon.hero);
			Assert.assertEquals("crystals", 3, inArena(DiamondKnight.Crystal.class));
			knight.HP = knight.HT/3 + 2;
			knight.damage(30, Dungeon.hero);
			Assert.assertEquals("portals", 1, inArena(DiamondKnight.Portal.class));
		}
	}

	@Test
	public void theLichsJarIsInTheArena() throws Exception {
		for (int i = 0; i < TRIES; i++){
			fight(Lich.class, i);
			Assert.assertEquals("jars", 1, inArena(JarOfSouls.class));
		}
	}

	//fights saved with something already in the camp
	@Test
	public void savedFightsArePutRight() throws Exception {
		fight(DwarfGeneral.class, 1);
		int camp = Dungeon.level.entrance() - 3*Dungeon.level.width();
		for (Mob m : Dungeon.level.mobs) if (m instanceof RivalBoss.Thing){
			m.pos = camp;
			m.HP = 17;
		}
		Dungeon.saveAll();
		Dungeon.loadGame(GamesInProgress.curSlot);
		Dungeon.level = Dungeon.loadLevel(GamesInProgress.curSlot);
		Assert.assertEquals("banners", 1, inArena(DwarfGeneral.Banner.class));
		for (Mob m : Dungeon.level.mobs) if (m instanceof RivalBoss.Thing) Assert.assertEquals("its health", 17, m.HP);
	}

	//a run lost to the old bug goes on from its entry in the rankings, once
	@Test
	public void aLostRunGoesBackToItsFight() throws Exception {
		GameSettings.put("rush_comeback", false);
		fight(DwarfGeneral.class, 3);
		Hero lost = Dungeon.hero;
		Rush.floorEntered(); //the level its fight asks for
		lost.belongings.weapon = new Greataxe();
		lost.belongings.weapon.level(9);
		lost.belongings.weapon.identify();
		PotionOfHaste quick = new PotionOfHaste();
		quick.collect();
		Dungeon.quickslot.setSlot(2, quick);
		lost.STR = 17;
		lost.HP = 0;
		int depth = Dungeon.depth, level = lost.lvl;
		Dungeon.fail(new DwarfGeneral.Soldier());

		//another run in between, not of the rush
		Dungeon.seed = 77;
		Dungeon.hero = null;
		Dungeon.init();

		Comeback back = Comeback.find();
		Assert.assertNotNull("the lost run was not found", back);
		Rankings.INSTANCE.unload();
		back = Comeback.find();
		Assert.assertNotNull("the lost run was not found after closing the game", back);
		call(back, "seed");
		Field chosen = Comeback.class.getDeclaredField("chosen");
		chosen.setAccessible(true);
		chosen.set(null, back);
		Rush.picked = true;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.init();
		Assert.assertNull("still waiting for the next run", chosen.get(null));
		Dungeon.switchLevel(Dungeon.newLevel(), -1);
		Dungeon.saveAll();
		Dungeon.loadGame(GamesInProgress.curSlot);
		Dungeon.switchLevel(Dungeon.loadLevel(GamesInProgress.curSlot), Dungeon.hero.pos);

		Hero hero = Dungeon.hero;
		Assert.assertEquals(Rush.BRANCH, Dungeon.branch);
		Assert.assertEquals("the fight", depth, Dungeon.depth);
		Assert.assertEquals("the level", level, hero.lvl);
		Assert.assertEquals("the strength", 17, hero.STR);
		Assert.assertEquals("full health", hero.HT, hero.HP);
		Assert.assertTrue("the weapon", hero.belongings.weapon instanceof Greataxe && hero.belongings.weapon.level() == 9);
		Assert.assertTrue("the quickslot", Dungeon.quickslot.getItem(2) instanceof PotionOfHaste);
		Assert.assertNotNull("a bag", hero.belongings.getItem(VelvetPouch.class));
		Assert.assertNotNull("healing", hero.belongings.getItem(PotionOfHealing.class));
		Assert.assertFalse("the camp has its loot", Dungeon.level.heaps.isEmpty());
		Assert.assertTrue("the way up is closed", Rush.shut(Dungeon.level.getTransition(LevelTransition.Type.REGULAR_ENTRANCE)));
		Assert.assertNull("only once", Comeback.find());

		Dungeon.hero.pos = Dungeon.level.width()/2 + 22*Dungeon.level.width();
		try {
			Dungeon.level.occupyCell(Dungeon.hero);
		} catch (NullPointerException noSprite){
			//as in fight()
		}
		int generals = 0;
		for (Mob m : Dungeon.level.mobs) if (m instanceof DwarfGeneral) generals++;
		Assert.assertEquals("the boss of the lost fight", 1, generals);
	}

	private static void call( Object on, String method ) throws Exception {
		java.lang.reflect.Method m = on.getClass().getDeclaredMethod(method);
		m.setAccessible(true);
		m.invoke(on);
	}
}
