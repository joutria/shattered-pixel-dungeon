package bot;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;

import java.io.File;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/** Every item the fork adds, the artifacts it combines them with, then the rest of the game's items. */
class Items {

	static List<Class<? extends Item>> pool(){
		List<Class<? extends Item>> fork = new ArrayList<>(), spd = new ArrayList<>();
		String dir = System.getProperty("classes");
		Path root = Paths.get(dir);
		try (Stream<Path> s = Files.walk(root)){
			s.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
				String n = root.relativize(p).toString().replace(File.separatorChar, '.').replaceAll("\\.class$", "");
				if (!n.startsWith("com.shatteredpixel.shatteredpixeldungeon.")) return;
				if (n.contains(".fork.dev.") || n.matches(".*\\$\\d+.*")) return;
				try {
					Class<?> c = Class.forName(n, false, Items.class.getClassLoader());
					if (!Item.class.isAssignableFrom(c) || Modifier.isAbstract(c.getModifiers()) || !Modifier.isPublic(c.getModifiers())) return;
					if (c.getEnclosingClass() != null && !Modifier.isStatic(c.getModifiers())) return;
					c.getDeclaredConstructor();
					String simple = c.getSimpleName();
					if (simple.equals("EscapeCrystal") || simple.equals("Amulet") || n.contains("Skill") || simple.contains("Placeholder") || simple.equals("Item") || simple.equals("Artifact")) return;
					//the hero's own backpack and the base of every bag: inside a backpack, they and the other bags would pass things around forever
					if (simple.equals("Backpack") || simple.equals("Bag")) return;
					@SuppressWarnings("unchecked") Class<? extends Item> ic = (Class<? extends Item>) c;
					if (n.contains(".fork.")) fork.add(ic);
					else if (n.contains(".artifacts.") || n.contains(".bags.") || n.contains(".quest.") || n.contains(".trinkets.")
							|| n.contains(".spells.") || n.contains(".keys.") || n.contains(".stones.")) spd.add(ic);
					else if (new Random(n.hashCode()).nextInt(3) == 0) spd.add(ic);
				} catch (Throwable ignored) {}
			});
		} catch (Exception e){
			Bot.error("listing items", e);
		}
		Random r = new Random(Long.parseLong(Bot.arg.getOrDefault("seed", "1")));
		Collections.shuffle(fork, r);
		Collections.shuffle(spd, r);
		List<Class<? extends Item>> all = new ArrayList<>(fork);
		all.addAll(spd);
		Bot.say("items to hand out: " + fork.size() + " from the fork, " + spd.size() + " from the game");
		return all;
	}
}
