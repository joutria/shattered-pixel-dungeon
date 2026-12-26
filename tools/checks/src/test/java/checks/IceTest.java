package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.SlipperyIce;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.utils.Callback;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;

/** Ice makes the hero slide, but never past the item they walk over or go for. */
public class IceTest extends Check {

	private Level level;
	private Hero hero;
	private SlipperyIce ice;
	private int middle;

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
		Camera.reset();
	}

	//a floor that is one big room of ice
	@Before
	public void iceRoom() throws Exception {
		GamesInProgress.curSlot = 1;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		Dungeon.hero = null;
		Dungeon.level = null;
		Dungeon.seed = 1000;
		Dungeon.customSeedText = "";
		Mob.clearHeldAllies();
		Headless.seedRandom(1000);
		Dungeon.init();
		Dungeon.depth = 1;
		Dungeon.branch = 0;
		level = Dungeon.newLevel();
		Dungeon.switchLevel(level, level.entrance());
		hero = Dungeon.hero;
		hero.sprite = new HeroSprite();
		new Group().add(hero.sprite);

		for (Mob m : level.mobs.toArray(new Mob[0])) Actor.remove(m);
		level.mobs.clear();
		level.heaps.clear();
		level.traps.clear();
		level.plants.clear();
		level.blobs.clear();
		level.transitions.clear();
		for (int i = 0; i < level.length(); i++){
			int x = i % level.width(), y = i / level.width();
			boolean edge = x == 0 || y == 0 || x == level.width() - 1 || y == level.height() - 1;
			level.map[i] = edge ? Terrain.WALL : Terrain.EMPTY;
		}
		level.buildFlagMaps();
		Arrays.fill(level.visited, true);
		for (int i = 0; i < level.length(); i++){
			if (!level.solid[i]) Blob.seed(i, SlipperyIce.PERMANENT, SlipperyIce.class, level);
		}
		ice = (SlipperyIce) level.blobs.get(SlipperyIce.class);
		middle = level.width() / 2 + level.height() / 2 * level.width();
	}

	@Test
	public void anItemOnIceCanBePickedUpFromAnywhere() throws Exception {
		ArrayList<Integer> missed = new ArrayList<>();
		int tried = 0;
		for (int dy = -8; dy <= 8; dy++){
			for (int dx = -8; dx <= 8; dx++){
				int from = middle + dx + dy * level.width();
				if (from == middle || !level.insideMap(from)) continue;
				tried++;
				dropItem(middle);
				stand(from);
				hero.curAction = new HeroAction.PickUp(middle);
				for (int turn = 0; turn < 20 && level.heaps.get(middle) != null && hero.curAction != null; turn++) turn();
				if (level.heaps.get(middle) != null) missed.add(from);
				level.heaps.clear();
			}
		}
		Assert.assertTrue("the room is too small to try", tried > 100);
		Assert.assertEquals("places from which the item can't be picked up, of " + tried, 0, missed.size());
	}

	@Test
	public void theHeroStopsOnAnItemInTheWay() throws Exception {
		dropItem(middle + 3);
		stand(middle);
		hero.curAction = new HeroAction.Move(middle + 9);
		turn();
		Assert.assertEquals("the hero slid past the item", middle + 3, hero.pos);
	}

	@Test
	public void theHeroStopsOnTheStairs() throws Exception {
		level.transitions.add(new LevelTransition(level, middle + 1, LevelTransition.Type.REGULAR_EXIT));
		stand(middle);
		hero.curAction = new HeroAction.Move(middle + 1);
		turn();
		Assert.assertEquals("the hero slid off the stairs", middle + 1, hero.pos);
	}

	@Test
	public void iceIsStillSlippery() throws Exception {
		stand(middle);
		hero.curAction = new HeroAction.Move(middle + 1);
		turn();
		Assert.assertEquals("the hero should slide four tiles", middle + 5, hero.pos);
	}

	private void dropItem( int cell ){
		Heap heap = new Heap();
		heap.pos = cell;
		heap.drop(new Food());
		level.heaps.put(cell, heap);
	}

	private void stand( int cell ){
		hero.pos = cell;
		ice.act(); //it sees where the hero stands before they move
	}

	//the hero acts, then the ice, then the slide it started ends
	private void turn() throws Exception {
		hero.act();
		ice.act();
		for (Actor a : Actor.all().toArray(new Actor[0])){
			if (!(a instanceof Pushing)) continue;
			Actor.remove(a);
			Field end = Pushing.class.getDeclaredField("callback");
			end.setAccessible(true);
			((Callback) end.get(a)).call();
		}
	}
}
