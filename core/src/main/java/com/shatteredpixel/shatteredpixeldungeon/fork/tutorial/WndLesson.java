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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.CommandWhistle;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Gem;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.CombatStyle;
import com.shatteredpixel.shatteredpixeldungeon.fork.skills.SkillsIndicator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

import java.util.ArrayList;

/**
 * What a room of the tutorial teaches: a row of pictures of the very things on the screen, with what to do
 * with each one, and the explanation under them.
 */
public class WndLesson extends Window {

	private static final int WIDTH_P = 120, WIDTH_L = 200, GAP = 2, PICTURE = 20;

	private final ArrayList<Image> images = new ArrayList<>();
	private final ArrayList<String> captions = new ArrayList<>();
	//if there is an arrow from the picture before to each one
	private final ArrayList<Boolean> follows = new ArrayList<>();

	public WndLesson( String key, String title, String message ){
		super();
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle bar = new IconTitle(Tutorial.icon(), title);
		bar.setRect(0, 0, width, 0);
		add(bar);

		pictures(key);
		float y = bar.bottom() + 2*GAP;
		if (!images.isEmpty()) y = row(width, y) + 2*GAP;

		RenderedTextBlock text = PixelScene.renderTextBlock(message, 6);
		text.maxWidth(width);
		text.setPos(0, y);
		add(text);
		resize(width, (int) text.bottom() + 2);
	}

	private float row( int width, float y ){
		ColorBlock back = new ColorBlock(width, 1, 0xFF222222);
		back.y = y;
		add(back);

		float slot = width / (float) images.size(), bottom = 0;
		for (int i = 0; i < images.size(); i++){
			Image image = images.get(i);
			image.x = i*slot + (slot - image.width())/2f;
			image.y = y + GAP + (PICTURE - image.height())/2f;
			PixelScene.align(image);
			add(image);

			if (follows.get(i)){
				Image arrow = Icons.get(Icons.ARROW);
				arrow.x = i*slot - arrow.width()/2f;
				arrow.y = y + GAP + (PICTURE - arrow.height())/2f;
				PixelScene.align(arrow);
				add(arrow);
			}

			RenderedTextBlock caption = PixelScene.renderTextBlock(Messages.get(WndLesson.class, captions.get(i)), 6);
			caption.align(RenderedTextBlock.CENTER_ALIGN);
			caption.maxWidth((int) slot - GAP);
			caption.hardlight(TITLE_COLOR);
			caption.setPos(i*slot + (slot - caption.width())/2f, y + GAP + PICTURE + GAP);
			PixelScene.align(caption);
			add(caption);
			bottom = Math.max(bottom, caption.bottom());
		}
		back.size(width, bottom + GAP - y);
		return y + back.height();
	}

	// ---- the pictures of each room ----

	private void add( Image image, String caption ){
		images.add(image);
		captions.add(caption);
		follows.add(false);
	}

	private void then( Image image, String caption ){
		add(image, caption);
		follows.set(follows.size() - 1, true);
	}

	private static Image item( Item item ){
		return new ItemSprite(item);
	}

	private static Image tile( int terrain ){
		return DungeonTerrainTilemap.tile(Dungeon.hero.pos, terrain);
	}

	//the buttons of the toolbar: Toolbar draws them from here too
	private static Image tool( int x ){
		return new Image(Assets.Interfaces.TOOLBAR, x, 0, 16, 16);
	}

	private void pictures( String key ){
		switch (key){
			case "f1r0":
				add(tile(Terrain.EMPTY), "tap_walk");
				add(tool(192), "tap");
				then(tile(Terrain.STATUE), "tap_read");
				break;
			case "f1r1":
				add(item(new WornShortsword()), "pick_up");
				then(tool(160), "open");
				then(item(new ScrollOfUpgrade().identify(false)), "upgrade");
				break;
			case "f1r2":
				add(new RatSprite(), "tap_attack");
				add(Icons.get(Icons.SLEEP), "surprise");
				break;
			case "f1r3":
				add(tile(Terrain.EMPTY_SP), "stand_here");
				then(tool(192), "tap_twice");
				then(item(new IronKey(1)), "pick_up");
				break;
			case "f1r4":
				add(tool(160), "open");
				then(item(new SmallRation()), "eat");
				add(item(new PotionOfHealing()), "drink");
				break;
			case "f1r5":
				add(item(new PotionOfLiquidFlame()), "throw");
				then(tile(Terrain.BARRICADE), "burn");
				break;
			case "f1r6":
				add(tile(Terrain.EXIT), "tap");
				break;
			case "f2r0":
				add(CombatStyle.style(Dungeon.hero).icon(), "tap");
				then(new StatueSprite(), "hit");
				break;
			case "f2r1":
				add(item(Gem.make(Gem.Kind.RUBY)), "use");
				then(item(new WornShortsword()), "choose");
				add(item(new ClothArmor()), "choose");
				break;
			case "f2r2":
				add(new GnollSprite(), "free");
				break;
			case "f2r2b":
				add(SkillsIndicator.icon(), "tap");
				then(item(new CommandWhistle()), "use");
				then(new GnollSprite(), "order");
				break;
			case "f2r3":
				add(item(new Sungrass.Seed()), "three");
				then(tile(Terrain.ALCHEMY), "brew");
				then(item(new PotionOfHealing()), "done");
				break;
			case "f2r4":
				add(item(new PotionOfLiquidFlame()), "throw");
				then(new BuffIcon(BuffIndicator.FIRE, true), "burn");
				then(new RatSprite(), "beat");
				break;
			case "f2r5":
				add(CombatStyle.style(Dungeon.hero).icon(), "ready");
				add(item(new PotionOfHealing()), "drink");
				then(new BruteSprite(), "beat");
				break;
		}
	}
}
