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


package com.shatteredpixel.shatteredpixeldungeon.fork.dev;

import com.shatteredpixel.shatteredpixeldungeon.fork.cutscene.StoryScene;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;

import java.util.ArrayList;

/**
 * Main dev menu window, opened from the in-game menu.
 */
public class WndDevMenu extends Window {

	//three columns in landscape so the whole menu fits on short screens
	private final int COLS       = PixelScene.landscape() ? 3 : 2;
	private final int WIDTH      = COLS == 3 ? 180 : 120;
	private static final int BTN_HEIGHT = 16;
	private static final int GAP        = 2;

	private float pos;
	private int col;
	private final ArrayList<RedButton> row = new ArrayList<>();

	public WndDevMenu(){
		super();

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get(DevMenu.class, "title"), 9 );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width()) / 2, 2 );
		PixelScene.align(title);
		add( title );
		pos = title.bottom() + 2;

		searchButton();

		for (Entry e : entries()){
			if (e.action == null) header(e.key);
			else button(e);
		}
		flush();

		resize( WIDTH, (int)pos );
	}

	/** One button of this menu, or a section title if it has no action. */
	static class Entry {
		final String key;
		final Runnable action;
		final boolean confirm; //asks before acting

		Entry( String key, Runnable action, boolean confirm ){
			this.key = key;
			this.action = action;
			this.confirm = confirm;
		}

		String title(){
			return Messages.get(DevMenu.class, key);
		}

		//god mode's two labels share one description
		String desc(){
			return Messages.get(DevMenu.class, (key.startsWith("god_mode") ? "god_mode" : key) + "_desc");
		}
	}

	private static void header( ArrayList<Entry> out, String key ){
		out.add(new Entry(key, null, false));
	}

	private static void button( ArrayList<Entry> out, String key, Runnable action ){
		out.add(new Entry(key, action, false));
	}

	//for actions that change the game right away
	private static void confirmButton( ArrayList<Entry> out, String key, Runnable action ){
		out.add(new Entry(key, action, true));
	}

	/** Everything in this menu, in display order. The search window lists it too. */
	static ArrayList<Entry> entries(){
		ArrayList<Entry> out = new ArrayList<>();

		header(out, "sec_spawn");
		button(out, "items", new Runnable() { public void run() {
			GameScene.show(new WndDevItems());
		}});
		button(out, "mobs", new Runnable() { public void run() {
			GameScene.show(new WndDevMobs());
		}});
		button(out, "elements", new Runnable() { public void run() {
			GameScene.show(new WndDevElements());
		}});
		confirmButton(out, "kill_all", new Runnable() { public void run() {
			DevMenu.killAllEnemies();
		}});

		header(out, "sec_hero");
		button(out, DevMenu.godMode(Dungeon.hero) ? "god_mode_on" : "god_mode_off", new Runnable() { public void run() {
			DevMenu.toggleGodMode();
		}});
		confirmButton(out, "heal", new Runnable() { public void run() {
			DevMenu.heal();
		}});
		confirmButton(out, "level_up", new Runnable() { public void run() {
			DevMenu.levelUp(1);
		}});
		confirmButton(out, "level_up_5", new Runnable() { public void run() {
			DevMenu.levelUp(5);
		}});
		confirmButton(out, "strength", new Runnable() { public void run() {
			DevMenu.addStrength();
		}});
		confirmButton(out, "gold", new Runnable() { public void run() {
			DevMenu.giveItem(Gold.class);
		}});
		button(out, "upgrade", new Runnable() { public void run() {
			GameScene.selectItem(new WndBag.ItemSelector() {
				@Override
				public String textPrompt() {
					return Messages.get(DevMenu.class, "upgrade_prompt");
				}
				@Override
				public boolean itemSelectable( Item item ) {
					return item.isUpgradable();
				}
				@Override
				public void onSelect( Item item ) {
					if (item != null){
						item.upgrade();
						item.identify();
						Item.updateQuickslot();
						GLog.p(Messages.get(DevMenu.class, "upgraded", item.name()));
					}
				}
			});
		}});
		confirmButton(out, "identify", new Runnable() { public void run() {
			DevMenu.identifyAll();
		}});

		header(out, "sec_map");
		confirmButton(out, "reveal", new Runnable() { public void run() {
			DevMenu.revealMap();
		}});
		button(out, "teleport", new Runnable() { public void run() {
			GameScene.selectCell(new CellSelector.Listener() {
				@Override
				public void onSelect( Integer cell ) {
					if (cell != null) DevMenu.teleportHero(cell);
				}
				@Override
				public String prompt() {
					return Messages.get(DevMenu.class, "teleport_prompt");
				}
			});
		}});
		button(out, "depth", new Runnable() { public void run() {
			GameScene.show(new WndDevDepth());
		}});

		header(out, "sec_fork");
		confirmButton(out, "time_night", new Runnable() { public void run() {
			DevMenu.skipTo(true);
		}});
		confirmButton(out, "time_day", new Runnable() { public void run() {
			DevMenu.skipTo(false);
		}});
		confirmButton(out, "pressure_up", new Runnable() { public void run() {
			DevMenu.addPressure(30);
		}});
		confirmButton(out, "pressure_reset", new Runnable() { public void run() {
			DevMenu.addPressure(-100);
		}});
		for (final com.shatteredpixel.shatteredpixeldungeon.fork.zones.ForkZones.Zone z
				: com.shatteredpixel.shatteredpixeldungeon.fork.zones.ForkZones.Zone.values()){
			confirmButton(out, z == com.shatteredpixel.shatteredpixeldungeon.fork.zones.ForkZones.Zone.VOLCANIC ? "go_rifts" : "go_" + z.id,
					new Runnable() { public void run() {
				DevMenu.goToZone(z);
			}});
		}
		confirmButton(out, "alt_door_here", new Runnable() { public void run() {
			DevMenu.altDoorHere();
		}});
		confirmButton(out, "echo_here", new Runnable() { public void run() {
			DevMenu.openEchoHere();
		}});
		confirmButton(out, "temple_here", new Runnable() { public void run() {
			DevMenu.openTempleHere();
		}});
		confirmButton(out, "rival_here", new Runnable() { public void run() {
			DevMenu.openRivalHere();
		}});
		confirmButton(out, "perk", new Runnable() { public void run() {
			DevMenu.offerPerk();
		}});
		for (final com.shatteredpixel.shatteredpixeldungeon.fork.living.DevLiving d
				: com.shatteredpixel.shatteredpixeldungeon.fork.living.DevLiving.values()){
			confirmButton(out, "living_" + d.name().toLowerCase(java.util.Locale.ENGLISH), new Runnable() { public void run() {
				d.run();
			}});
		}

		header(out, "sec_freeze");
		for (final DevFreeze f : DevFreeze.values()){
			confirmButton(out, "freeze_" + f.name().toLowerCase(java.util.Locale.ENGLISH), new Runnable() { public void run() {
				f.run();
			}});
		}

		header(out, "sec_scenes");
		for (final StoryScene scene : StoryScene.values()){
			button(out, "scene_" + scene.name().toLowerCase(java.util.Locale.ENGLISH), new Runnable() { public void run() {
				scene.replay();
			}});
		}

		return out;
	}

	private void header( String key ){
		flush();
		RenderedTextBlock txt = PixelScene.renderTextBlock( Messages.get(DevMenu.class, key), 7 );
		txt.hardlight( TITLE_COLOR );
		txt.setPos( 0, pos + GAP );
		PixelScene.align(txt);
		add( txt );
		pos = txt.bottom() + GAP;
	}

	private void searchButton(){
		RedButton btn = new RedButton( Messages.get(DevMenu.class, "search"), 8 ){
			@Override
			protected void onClick() {
				hide();
				GameScene.show(new WndDevSearch());
			}
			@Override
			protected String hoverText() {
				return Messages.get(DevMenu.class, "search_desc");
			}
		};
		btn.icon(Icons.MAGNIFY.get());
		add( btn );
		btn.setRect( 0, pos + GAP, WIDTH, BTN_HEIGHT + 2 );
		pos = btn.bottom() + GAP;
	}

	//buttons are laid out COLS per row; each one closes this window and runs its action.
	//On desktop, resting the mouse on a button says what it does.
	private void button( final Entry e ){
		RedButton btn = new RedButton( e.title(), 7 ){
			@Override
			protected void onClick() {
				hide();
				run(e, new Runnable() {
					@Override
					public void run() {
						GameScene.show(new WndDevMenu());
					}
				});
			}
			@Override
			protected String hoverText() {
				return e.desc();
			}
		};
		btn.multiline = true;
		add( btn );
		float w = (WIDTH - GAP * (COLS - 1)) / (float)COLS;
		btn.setRect( col * (w + GAP), pos, w, BTN_HEIGHT );
		row.add( btn );
		col++;
		if (col >= COLS) flush();
	}

	//actions that change the game right away ask first, and "Back" returns to where they were picked
	static void run( Entry e, Runnable onBack ){
		if (e.confirm) WndDevPick.show(null, e.title(), e.desc(), Messages.get(DevMenu.class, "do_it"), e.action, onBack);
		else e.action.run();
	}

	private void flush(){
		if (col > 0){
			//a row is as tall as its tallest label
			int h = BTN_HEIGHT;
			for (RedButton b : row) h = Math.max( h, (int)Math.ceil(b.reqHeight()) );
			for (RedButton b : row) b.setSize( b.width(), h );
			row.clear();
			col = 0;
			pos += h + GAP;
		}
	}
}
