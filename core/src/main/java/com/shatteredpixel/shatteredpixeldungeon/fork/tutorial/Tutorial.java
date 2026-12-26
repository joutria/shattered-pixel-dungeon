/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Pixel dungeon fork additions
 * Copyright (C) 2026 fork contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.fork.tutorial;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.Rush;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;

/**
 * The tutorial: a run of its own with two fixed floors (branch 21). The first teaches the basics and the
 * second what only this game has. Each room teaches one thing and its gate opens once it is done.
 * It never reaches the rankings, and dying only takes you back to the start of the room.
 */
public class Tutorial {

	public static final int BRANCH = 21;
	public static final int FLOORS = 2;

	//set by start, used up by the next new run: the floor to begin on, 0 for a normal run
	private static int picked = 0;

	public static boolean in(){
		return Dungeon.branch == BRANCH;
	}

	//picked for the run about to be made
	public static boolean starting(){
		return picked != 0;
	}

	static TutorialLevel level(){
		return in() && Dungeon.level instanceof TutorialLevel ? (TutorialLevel) Dungeon.level : null;
	}

	// ---- getting in ----

	//asks which floor to begin on. From the welcome screen, "play now" stands in for "back"
	public static void offer( final Runnable playNow ){
		ShatteredPixelDungeon.scene().addToFront(new WndOptions(icon(), Messages.get(Tutorial.class, "title"),
				Messages.get(Tutorial.class, playNow == null ? "explain" : "first_time"),
				Messages.get(Tutorial.class, "from_start"), Messages.get(Tutorial.class, "skip_basics"),
				Messages.get(Tutorial.class, playNow == null ? "back" : "play_now")){
			@Override
			protected void onSelect( int index ){
				if (index < 2) start(index + 1);
				else if (playNow != null) playNow.run();
			}
		});
	}

	static ItemSprite icon(){
		return new ItemSprite(ItemSpriteSheet.MASTERY);
	}

	public static void start( int floor ){
		int slot = GamesInProgress.firstEmpty();
		if (slot == -1){
			ShatteredPixelDungeon.scene().addToFront(new WndTitledMessage(icon(), Messages.get(Tutorial.class, "title"),
					Messages.get(Tutorial.class, "no_slot")));
			return;
		}
		SPDSettings.intro(false);
		GamesInProgress.curSlot = slot;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		GamesInProgress.randomizedClass = false;
		picked = floor;
		Rush.picked = false;
		com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop.picked = com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop.NOT;
		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.initSeed();
		ActionIndicator.clearAction();
		InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
		Game.switchScene(InterlevelScene.class);
	}

	//Dungeon.init, once the hero is ready
	public static void newRun(){
		if (picked == 0) return;
		Dungeon.depth = picked;
		Dungeon.branch = BRANCH;
		picked = 0;
		//a chosen seed or challenges are for real runs, and a seed would withhold the badge
		Dungeon.customSeedText = "";
		Dungeon.challenges = 0;

		Hero hero = Dungeon.hero;
		Food food = hero.belongings.getItem(Food.class);
		if (food != null) food.detachAll(hero.belongings.backpack);
		if (Dungeon.depth == 1){
			//they are waiting in the armory
			hero.belongings.weapon = null;
			hero.belongings.armor = null;
		} else {
			hero.belongings.weapon.upgrade();
			new PotionOfHealing().collect();
		}
	}

	// ---- while playing ----

	//ForkHooks.levelSwitched, in place of the trackers of a real run
	public static void levelSwitched( Hero hero ){
		Statistics.deepestFloor = Math.max(Statistics.deepestFloor, Dungeon.depth); //so that you "go down" to a floor, not "back" to it
		if (hero.buff(Watcher.class) == null) Buff.affect(hero, Watcher.class);
	}

	//ForkHooks.floorEntered
	public static void floorEntered(){
		TutorialLevel level = level();
		if (level != null) level.begin();
	}

	//WndInfoCell: reading about something on the map
	public static void examined( int cell ){
		TutorialLevel level = level();
		if (level != null) level.examined(cell);
	}

	//ForkHooks.searchedNothing
	public static void searchedNothing(){
		TutorialLevel level = level();
		if (level != null) level.searchedNothing();
	}

	//AllyOrders.acknowledge
	public static void ordered(){
		TutorialLevel level = level();
		if (level != null) level.ordered();
	}

	//Chasm.heroJump: the chasm is only there to throw things over it
	public static boolean noJump(){
		if (!in()) return false;
		GLog.w(Messages.get(Tutorial.class, "chasm_desc"));
		return true;
	}

	//Hero.die: back to the start of the room instead
	public static boolean saved( Hero hero ){
		TutorialLevel level = level();
		if (level == null) return false;
		hero.interrupt();
		hero.HP = hero.HT;
		PotionOfHealing.cure(hero);
		Buff.detach(hero, Burning.class);
		Hunger hunger = hero.buff(Hunger.class);
		if (hunger != null && hunger.isStarving()) hunger.satisfy(Hunger.HUNGRY);
		Blob fire = level.blobs.get(Fire.class);
		if (fire != null) fire.fullyClear();
		level.restartRoom();
		GameScene.flash(0x80FFFF40);
		GLog.p(Messages.get(Tutorial.class, "saved"));
		return true;
	}

	//looks after the current room, turn by turn
	public static class Watcher extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean act(){
			TutorialLevel level = level();
			if (level != null) level.check();
			spend(TICK);
			return true;
		}
	}

	// ---- getting out ----

	//ForkWorld.closed: true if these stairs don't take you to another floor
	public static boolean stairs( LevelTransition t ){
		TutorialLevel level = level();
		if (level == null) return false;
		if (t.type == LevelTransition.Type.SURFACE){
			ask("leave_title", "leave", "leave_yes", "leave_no");
			return true;
		}
		if (t.type == LevelTransition.Type.REGULAR_EXIT && Dungeon.depth == FLOORS){
			if (level.complete()) ask("done_title", "done", "done_yes", "done_no");
			else GLog.w(Messages.get(Tutorial.class, "exit_shut"));
			return true;
		}
		return false;
	}

	private static void ask( final String title, final String text, final String yes, final String no ){
		//stairs are used on the actor thread
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				GameScene.show(new WndOptions(icon(), Messages.get(Tutorial.class, title), Messages.get(Tutorial.class, text),
						Messages.get(Tutorial.class, yes), Messages.get(Tutorial.class, no)){
					@Override
					protected void onSelect( int index ){
						if (index == 0) leave();
					}
				});
			}
		});
	}

	//nothing of it is kept but the badge
	static void leave(){
		RetryButton.forget();
		Dungeon.deleteGame(GamesInProgress.curSlot, true);
		Dungeon.hero = null;
		GamesInProgress.selectedClass = null;
		GamesInProgress.curSlot = GamesInProgress.firstEmpty();
		ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
	}

	static void tell( final String key, final String title, final String text ){
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				if (ShatteredPixelDungeon.scene() instanceof GameScene) GameScene.show(new WndLesson(key, title, text));
			}
		});
	}
}
