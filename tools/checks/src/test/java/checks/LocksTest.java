package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Group;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;

/**
 * Enemies act in one thread and the screen is drawn in another. If each holds something the other waits for, the
 * game freezes for good, with no error: these checks look at who holds what.
 */
public class LocksTest extends Check {

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = 1000;
		Dungeon.customSeedText = "";
		Headless.seedRandom(1000);
		Dungeon.init();
		Dungeon.level = Dungeon.newLevel();
	}

	//an enemy marks the cells it is about to hit (gnoll geomancer, Yog...) while the screen is drawing older marks
	@Test(timeout = 30_000)
	public void markingCellsNeverBlocksTheMarksBeingDrawn() throws Exception {
		GameScene scene = new GameScene();
		Group marks = new Group();
		Field group = GameScene.class.getDeclaredField("targetedCells"), current = GameScene.class.getDeclaredField("scene");
		group.setAccessible(true);
		current.setAccessible(true);
		group.set(scene, marks);
		Object before = current.get(null);
		current.set(null, scene);
		try {
			Thread enemy = new Thread(() -> GameScene.targetedCell(50, 1f), "enemy");
			Thread fading = new Thread(() -> { synchronized (TargetedCell.cells) { TargetedCell.cells.remove(51); } }, "fading mark");
			synchronized (marks) { //what drawing the marks holds
				enemy.start();
				while (enemy.getState() != Thread.State.BLOCKED && enemy.isAlive()) Thread.sleep(5);
				Assert.assertTrue("marking a cell didn't use the group of marks: this check no longer checks anything", enemy.isAlive());
				fading.start(); //what a mark does when it fades, while it is being drawn
				fading.join(3000);
				Assert.assertFalse("marking a cell keeps the list of cells while waiting for the screen: the game can freeze", fading.isAlive());
			}
			enemy.join(5000);
			Assert.assertTrue("the cell was not marked", TargetedCell.cells.containsKey(50));
		} finally {
			current.set(null, before);
			TargetedCell.cells.clear();
		}
	}

	//a creature dies or arrives in one thread while the other gives it a buff
	@Test(timeout = 30_000)
	public void addingAndRemovingCreaturesNeverBlocksTheRest() throws Exception {
		Rat rat = new Rat();
		rat.pos = 50;
		for (Runnable change : new Runnable[]{ () -> Actor.add(rat), () -> Actor.remove(rat) }){
			Thread changing = new Thread(change, "creature");
			Thread other = new Thread(() -> Actor.findChar(1), "anything else");
			synchronized (rat) { //what giving it a buff holds
				changing.start();
				while (changing.getState() != Thread.State.BLOCKED && changing.isAlive()) Thread.sleep(5);
				Assert.assertTrue("the creature's own lock was not used: this check no longer checks anything", changing.isAlive());
				other.start();
				other.join(3000);
				Assert.assertFalse("the list of actors is kept while waiting for a creature: the game can freeze", other.isAlive());
			}
			changing.join(5000);
		}
		Assert.assertNull(Actor.findChar(50));
	}
}
