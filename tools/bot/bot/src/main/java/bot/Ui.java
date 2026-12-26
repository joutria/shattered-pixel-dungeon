package bot;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/** Opens every screen and window the fork adds, takes its picture and checks its layout. */
class Ui {

	static final String P = "com.shatteredpixel.shatteredpixeldungeon.";
	static final String[] SCENES = {"scenes.TitleScene", "scenes.ChangesScene", "scenes.AboutScene", "scenes.HeroSelectScene",
			"scenes.StartScene", "scenes.RankingsScene", "scenes.JournalScene", "scenes.BadgesScene", "scenes.NewsScene"};
	static final String[] WINDOWS = {"windows.WndHero", "windows.WndJournal", "windows.WndSettings", "windows.WndGame",
			"fork.skills.WndSkills", "fork.route.WndRouteMap", "fork.WndForkSettings", "fork.WndForkProfiles",
			"fork.WndCombatStyle", "fork.report.WndBugReport", "fork.report.WndRunLog", "ally:orders", "ally:info", "ally:skills", "item:big",
			"metamorph:1", "metamorph:2"};

	static int step = 0, wait = 0, sceneIdx = 0, wndIdx = 0, itemIdx = 0, tab = 0;
	static List<Item> items;
	static Window open;

	static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob ally;

	static Window special(String n) throws Exception {
		if (ally == null){
			ally = new com.shatteredpixel.shatteredpixeldungeon.fork.allies.Dragon();
			for (int o : com.watabou.utils.PathFinder.NEIGHBOURS8){
				int c = Dungeon.hero.pos + o;
				if (Dungeon.level.passable[c] && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c) == null){ ally.pos = c; break; }
			}
			ally.alignment = com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ALLY;
			GameScene.add(ally);
			com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyProgress.data(ally).lvl = 6;
		}
		if (n.startsWith("metamorph:")){
			//the scroll of metamorphosis offers one talent per hero: with the fork's heroes, many more than Shattered's five
			int tier = Integer.parseInt(n.substring(n.indexOf(':') + 1));
			Field item = Item.class.getDeclaredField("curItem"); item.setAccessible(true);
			item.set(null, new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis());
			Field user = Item.class.getDeclaredField("curUser"); user.setAccessible(true);
			user.set(null, Dungeon.hero);
			Field byUse = com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class.getDeclaredField("identifiedByUse");
			byUse.setAccessible(true); byUse.set(null, true);
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t = Dungeon.hero.talents.get(tier - 1).keySet().iterator().next();
			return new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.WndMetamorphReplace(t, tier);
		}
		switch (n){
			case "ally:orders": return new com.shatteredpixel.shatteredpixeldungeon.fork.allies.WndAllyOrders(ally);
			case "ally:info": return new com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob(ally);
			case "ally:skills": return new com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllySkills.WndAllySkills(ally);
			default:
				Item it = (Item) Class.forName(P + "fork.items.staffs.Staffs$Frost").getDeclaredConstructor().newInstance();
				it.identify();
				return new WndUseItem(null, it);
		}
	}

	static void tick(Bot bot, Scene s) throws Exception {
		wait++;
		switch (step){
			case 0: //scenes
				if (sceneIdx >= SCENES.length){ step = 1; bot.newGame(); wait = 0; return; }
				if (wait == 1){
					try { Game.switchScene((Class) Class.forName(P + SCENES[sceneIdx])); }
					catch (ClassNotFoundException e){ sceneIdx++; wait = 0; }
					return;
				}
				if (wait == 50){
					String n = s.getClass().getSimpleName();
					Bot.shot("scene-" + n);
					Layout.checkScene(s, n);
					sceneIdx++; wait = 0;
				}
				return;
			case 1: //into the game
				if (s instanceof GameScene && wait > 30 && wait % 20 == 0){
					Window w = bot.topWindow(s);
					if (w != null){ w.hide(); return; }
				}
				if (s instanceof GameScene && Dungeon.hero != null && Dungeon.hero.ready && wait > 120 && bot.topWindow(s) == null){
					Bot.shot("hud-empty");
					items = new ArrayList<>();
					for (Class<? extends Item> c : Items.pool()){
						if (!c.getName().contains(".fork.") && !c.getName().contains(".artifacts.")) continue;
						try { Item it = c.getDeclaredConstructor().newInstance(); it.identify(); items.add(it); } catch (Throwable t){ /* listed by the bot */ }
					}
					for (Item it : items) it.collect(Dungeon.hero.belongings.backpack);
					step = 2; wait = 0;
				}
				return;
			case 2: //the fork's windows, each tab
				if (wait == 1 && open == null){
					if (wndIdx >= WINDOWS.length){ step = 3; wait = 0; Bot.shot("hud-full"); return; }
					String n = WINDOWS[wndIdx];
					try {
						if (n.startsWith("ally:") || n.startsWith("item:") || n.startsWith("metamorph:")){
							open = special(n);
							GameScene.show(open);
							tab = 0;
							return;
						}
						Class<?> c = Class.forName(P + n);
						open = (Window) c.getDeclaredConstructor().newInstance();
						GameScene.show(open);
						tab = 0;
					} catch (ClassNotFoundException e){
						wndIdx++; wait = 0;
					} catch (Throwable t){
						Bot.error("opening " + n, t);
						wndIdx++; wait = 0;
					}
					return;
				}
				if (wait == 8 && open != null){
					String n = WINDOWS[wndIdx] + (open instanceof WndTabbed ? " tab " + tab : "");
					Layout.check(open, n);
					Bot.shot("ui-" + n);
					if (open instanceof WndTabbed){
						@SuppressWarnings("unchecked") List<Object> tabs = (List<Object>) Bot.get(open, "tabs");
						if (tab + 1 < tabs.size()){
							tab++;
							Method sel = null;
							for (Method m : WndTabbed.class.getDeclaredMethods()) if (m.getName().equals("select") && m.getParameterTypes()[0] == int.class) sel = m;
							sel.setAccessible(true);
							sel.invoke(open, tab);
							wait = 2;
							return;
						}
					}
					open.hide(); open = null; wndIdx++; wait = 0;
				}
				return;
			case 3: //every fork item's window
				if (wait == 1){
					if (itemIdx >= items.size()){ bot.finish("ui done"); return; }
					try { open = new WndUseItem(null, items.get(itemIdx)); GameScene.show(open); }
					catch (Throwable t){ Bot.error("item window of " + items.get(itemIdx).getClass().getName(), t); open = null; itemIdx++; wait = 0; }
					return;
				}
				if (wait == 5){
					if (open != null){
						String n = "item " + items.get(itemIdx).getClass().getName().replace(P, "");
						Layout.check(open, n);
						if (itemIdx % 6 == 0 || Layout.lastReported) Bot.shot("ui-" + n);
						open.hide(); open = null;
					}
					itemIdx++; wait = 0;
				}
		}
	}
}
