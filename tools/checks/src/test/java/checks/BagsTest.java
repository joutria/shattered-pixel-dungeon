package checks;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Random;

/** Picking up bags with a full backpack: nothing is lost, and it always ends. */
public class BagsTest extends Check {

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
	}

	@Test
	public void bagsPickedUpWithAFullBackpack() throws Exception {
		for (int run = 0; run < 100; run++){
			for (ForkSettings.Feature f : ForkSettings.Feature.values()) ForkSettings.set(f, f.defaultOn);
			GamesInProgress.curSlot = 1;
			GamesInProgress.selectedClass = HeroClass.values()[run % HeroClass.values().length];
			Dungeon.hero = null;
			Dungeon.level = null;
			Dungeon.seed = 1000 + run;
			Dungeon.customSeedText = "";
			Headless.seedRandom(1000 + run);
			Dungeon.init();
			Random r = new Random(run);
			Generator.Category[] kinds = { Generator.Category.WAND, Generator.Category.MISSILE, Generator.Category.POTION,
					Generator.Category.SCROLL, Generator.Category.SEED, Generator.Category.STONE, Generator.Category.WAND };
			Bag pack = Dungeon.hero.belongings.backpack;
			for (int i = 0; i < 120; i++){
				Item it;
				int k = r.nextInt(12);
				if (k == 0) it = new MagicalHolster();
				else if (k == 1) it = new Bag[]{ new PotionBandolier(), new ScrollHolder(), new VelvetPouch() }[r.nextInt(3)];
				else it = Generator.random(kinds[r.nextInt(r.nextBoolean() ? 2 : kinds.length)]);
				String what = "run " + run + ", item " + i + " " + it.getClass().getSimpleName();
				int before = count(), adding = it.quantity();
				boolean taken;
				try {
					taken = it.collect();
				} catch (StackOverflowError e){
					throw new AssertionError(what + " never ends", e);
				}
				Assert.assertEquals(what + ": items were lost or doubled", before + (taken ? adding : 0), count());
				if (r.nextInt(4) == 0){
					ArrayList<Item> all = new ArrayList<>();
					for (Item o : Dungeon.hero.belongings.backpack) all.add(o);
					Item out = all.get(r.nextInt(all.size()));
					try {
						if (r.nextBoolean()) out.detach(pack); else out.detachAll(pack);
					} catch (StackOverflowError e){
						throw new AssertionError("taking out " + out.getClass().getSimpleName() + " after " + what + " never ends", e);
					}
				}
			}
		}
	}

	private static int count(){
		IdentityHashMap<Item, Boolean> seen = new IdentityHashMap<>();
		int n = 0;
		for (Item i : Dungeon.hero.belongings.backpack){
			Assert.assertNull(i.getClass().getSimpleName() + " is in two places", seen.put(i, true));
			n += i.quantity();
		}
		return n;
	}
}
