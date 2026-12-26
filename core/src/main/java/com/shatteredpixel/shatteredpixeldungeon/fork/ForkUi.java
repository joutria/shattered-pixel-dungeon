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

package com.shatteredpixel.shatteredpixeldungeon.fork;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WellWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.fork.alchemy.ForkRecipes;
import com.shatteredpixel.shatteredpixeldungeon.fork.alchemy.PactSap;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyMark;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyOrders;
import com.shatteredpixel.shatteredpixeldungeon.fork.badges.BadgeSky;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.ForkClasses;
import com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevMenu;
import com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevTag;
import com.shatteredpixel.shatteredpixeldungeon.fork.echoes.EchoMirrors;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.ForkBlobs;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.PuddleTiles;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.WellDecor;
import com.shatteredpixel.shatteredpixeldungeon.fork.farewell.Farewell;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Gem;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Heirloom;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.SmithSockets;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.Burden;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.CombatStyle;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.Pressure;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.PressureBar;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.StyleIndicator;
import com.shatteredpixel.shatteredpixeldungeon.fork.skills.SkillsIndicator;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.bags.TokenPouch;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.gear.Gear;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.staffs.SummonStaff;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.ErrorReports;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.RunLogSender;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.WndBugReport;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.WndRunLog;
import com.shatteredpixel.shatteredpixeldungeon.fork.rivals.RivalBoss;
import com.shatteredpixel.shatteredpixeldungeon.fork.route.RouteMap;
import com.shatteredpixel.shatteredpixeldungeon.fork.route.WndRouteMap;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.RushButton;
import com.shatteredpixel.shatteredpixeldungeon.fork.story.AmuletVoice;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.RetryButton;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.Tutorial;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.TutorialBanner;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.TutorialButton;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.WndSkins;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.WndWorkshop;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.BurdenBar;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.HudText;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.InterfaceStyle;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.ItemGrowth;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.ItemPanel;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.TitleScenery;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.WindowScroll;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.WndInterfaceStyles;
import com.shatteredpixel.shatteredpixeldungeon.fork.update.ForkUpdateBar;
import com.shatteredpixel.shatteredpixeldungeon.fork.update.ForkUpdateButton;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.ZoneGates;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickRecipe;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;
import com.watabou.utils.RectF;

import java.util.ArrayList;

/**
 * The same as {@link ForkHooks} for SPD's scenes, windows and other parts of the interface.
 */
public class ForkUi {

	//page of the alchemy guide with the fork's recipes
	public static final int RECIPES_PAGE = ForkRecipes.PAGE;

	// *** The game's screen ***

	//GameScene: the ways into the old bosses
	public static Group mirrors(){
		return new EchoMirrors();
	}

	//GameScene: the tutorial
	public static void addTutorialBanner( GameScene scene, float midX, float y0 ){
		TutorialBanner.add(scene, midX, y0);
	}

	//GameScene: the Amulet calls
	public static void floorShown(){
		AmuletVoice.arrive();
	}

	//GameScene: not in the dungeon yet
	public static boolean beforeDungeon(){
		return Farewell.in() || Workshop.in();
	}

	//GameScene.examineObject: ally orders
	public static boolean examine( Object o ){
		return AllyOrders.examine(o);
	}

	//GameScene: room for the pressure meter
	public static int pressureShift( boolean large ){
		return PressureBar.shift(large);
	}

	//GameScene.layoutTags: combat styles and abilities
	public static float placeStyleTag( float left, float bottom, float width, boolean flipped ){
		float style = StyleIndicator.place(left, bottom, width, flipped);
		float top = SkillsIndicator.place(left, style, width, flipped);
		//the tutorial's retry button goes beside them, or in their place if both are off
		if (top == bottom && RetryButton.shown()) top = bottom - Tag.SIZE;
		RetryButton.place(left, top, width, flipped, SkillsIndicator.beside() ? 2 : 1);
		return top;
	}

	//GameScene.layoutTags: the messages leave room for the abilities tag when it is beside the other one
	public static void fitLog( Component log, float y, boolean tagsOnLeft ){
		int tags = (SkillsIndicator.beside() ? 1 : 0) + (RetryButton.shown() ? 1 : 0);
		if (tags == 0) return;
		log.setRect(log.left() + (tagsOnLeft ? tags*Tag.SIZE : 0), y, log.width() - tags*Tag.SIZE, 0);
	}

	//StatusPane
	public static float hudTextAlpha(){
		return HudText.alpha();
	}

	public static float hudTextScale(){
		return HudText.scale();
	}

	//BuffIndicator: has its own meter
	public static boolean hiddenBuff( Buff buff ){
		return Pressure.hiddenInBuffBar(buff);
	}

	//Window: only when taller than the screen
	public static WindowScroll fitScroll( WindowScroll current, Window window, float top, float fullHeight ){
		return WindowScroll.fit(current, window, top, fullHeight);
	}

	//CharSprite.draw: ring under allies
	public static void drawAllyMark( CharSprite sprite ){
		AllyMark.draw(sprite);
	}

	//MenuPane: was "v" + Game.version
	public static String versionLabel(){
		return ForkChanges.versionLabel();
	}

	// *** Slots, bags and items ***

	//InventoryPane and WndBag: are there slots for a helmet and a shield?
	public static boolean gearSlots(){
		return Gear.on();
	}

	//InventoryPane and WndBag: how loaded the hero is
	public static int slotLoad( int index ){
		return Burden.slotTier(index);
	}

	//InventorySlot
	public static int loadColor( int tier ){
		return Burden.color(tier);
	}

	//ItemSlot: experience of items that level up
	public static float growthFill( Item item ){
		return ItemGrowth.slotFill(item);
	}

	//WndInfoItem: experience of items that grow, and comparison with what you wear. Null for the rest
	public static ItemPanel itemPanel( Item item, int width ){
		return ItemPanel.of(item, width);
	}

	//WndInfoItem: heirlooms tell who carried them
	public static String itemStory( Item item ){
		return Heirloom.story(item);
	}

	// *** Classes ***

	//Icons and WndHeroInfo: the borrowed classes
	public static int classIcon( HeroClass cls ){
		return ForkClasses.classIcon(cls);
	}

	public static Image[] classInfoIcons( HeroClass cls ){
		return ForkClasses.infoIcons(cls);
	}

	//SurfaceScene
	public static Image classAvatar( HeroClass cls ){
		return ForkClasses.avatar(cls);
	}

	//WndHeroInfo: combat styles
	public static String styleInfo( HeroClass cls ){
		return CombatStyle.classInfo(cls);
	}

	public static Image[] withStyleIcon( HeroClass cls, Image[] icons ){
		return CombatStyle.withIcon(cls, icons);
	}

	// *** Cells ***

	//WndInfoCell: the mirrors into the echoes stand on plain floor
	public static Image cellIcon( int cell ){
		return EchoMirrors.icon(cell);
	}

	//WndInfoCell: which kind of well
	public static String wellName( int cell ){
		return WellDecor.name(cell);
	}

	//WndInfoCell: the tutorial
	public static void cellExamined( int cell ){
		Tutorial.examined(cell);
	}

	// *** Alchemy guide ***

	//QuickRecipe and WndJournal: the page with the fork's recipes
	public static ArrayList<QuickRecipe> recipesGuide(){
		return ForkRecipes.guide();
	}

	public static String recipesTitle(){
		return ForkRecipes.title();
	}

	public static String recipesText(){
		return ForkRecipes.body();
	}

	//WndJournal
	public static int recipePages(){
		return ForkRecipes.pages();
	}

	public static boolean recipePageFound( int page ){
		return ForkRecipes.found(page);
	}

	// *** Title, endings and updates ***

	//TitleScene: a run the killswitch stopped, error reports, anonymous run logs. One question at a time
	public static void titleShown( Scene title ){
		if (Killswitch.atTitle(title)) return;
		if (ErrorReports.atTitle(title)) return;
		RunLogSender.atTitle(title);
	}

	//WelcomeScene: new players are asked if they want the tutorial
	public static void offerTutorial( Runnable playNow ){
		Tutorial.offer(playNow);
	}

	//AmuletScene: the Amulet speaks
	public static String amuletOffer(){
		return AmuletVoice.offer();
	}

	//AmuletScene: the wish comes true before the run ends
	public static void amuletUsed( PixelScene scene, Callback after ){
		AmuletVoice.showUsed(scene, after);
	}

	//SurfaceScene: the dream ends
	public static void surfaceShown( PixelScene scene ){
		AmuletVoice.showSurface(scene);
	}

	//PixelScene: update download bar
	public static void updateSceneBar( Scene scene ){
		ForkUpdateBar.update(scene);
	}

	public static void drawSceneBar(){
		ForkUpdateBar.draw();
	}

	//ShatteredPixelDungeon.create: the look the player chose for the interface
	public static void loadStyle(){
		InterfaceStyle.load();
	}

	//TitleBackground: what is behind the menus, null for SPD's
	public static Group titleScenery( float width, float height ){
		return TitleScenery.create(width, height);
	}

	//TitleBackground.reset: back from the dungeon, to another place
	public static void leaveTitle(){
		TitleScenery.leave();
	}

	//WndSettings, interface tab
	public static RedButton styleButton(){
		return WndInterfaceStyles.button();
	}

	//WndGame: feature switches
	public static RedButton settingsButton( Window menu ){
		return WndForkSettings.menuButton(menu);
	}

	// *** Pieces of windows and scenes ***

	//GameScene.create: the pressure meter sits between the health bar and the buffs. Returns how far it pushes the buffs
	public static int setupPressure( boolean large, RectF cutout ){
		PressureBar.setup(large, cutout);
		return large ? 0 : PressureBar.shift(false);
	}

	//GameScene.create: combat styles and abilities
	public static void addStyleTag( Group scene, Camera camera ){
		StyleIndicator style = new StyleIndicator();
		style.camera = camera;
		scene.add(style);
		SkillsIndicator skills = new SkillsIndicator();
		skills.camera = camera;
		scene.add(skills);
		RetryButton.add(scene, camera);
	}

	//GameScene.addBlobSprite: puddles and ice lie on the floor, under creatures and items. False for the rest
	public static boolean addFloorBlob( Blob blob, Group floor ){
		if (!ForkBlobs.onFloor(blob)) return false;
		PuddleTiles puddle = PuddleTiles.of(blob);
		if (puddle != null) floor.addToBack(puddle);
		floor.add(new BlobEmitter(blob));
		return true;
	}

	//GameScene.addBlobSprite: each kind of well has its surroundings
	public static void addWellDecor( Blob blob, Group floor ){
		WellDecor well = WellDecor.of(blob);
		if (well != null) floor.addToBack(well);
	}

	//MenuPane: the floor number opens the route map; its current floor describes the feeling. False if there is no map
	public static boolean openRouteMap(){
		if (Workshop.in()){ //five floors one after another need no map
			Workshop.showGoals();
			return true;
		}
		if (!RouteMap.on() || ForkHooks.ownStart()) return false;
		GameScene.show(new WndRouteMap());
		return true;
	}

	//MenuPane: opens the dev menu in one tap, null when it is off
	public static DevTag devTag(){
		return DevMenu.enabled() ? new DevTag() : null;
	}

	//InventoryPane and WndBag: slots of the main backpack that the hero's load needs
	public static int backpackSlots(){
		return Burden.slots(Dungeon.hero);
	}

	//InventoryPane: slots in use in this bag. Another bag's window starts with the bag itself
	public static int bagSlots( Bag bag ){
		if (bag == Dungeon.hero.belongings.backpack) return backpackSlots();
		return 1 + bag.items.size();
	}

	//WndBag: the most slots in use in any bag, so that every tab fits in the same window. More items than slots happen
	//when the bigger backpack is switched off during a run
	public static int mostBagSlots(){
		int most = backpackSlots();
		for (Bag bag : Dungeon.hero.belongings.getBags()) most = Math.max(most, bagSlots(bag));
		return most;
	}

	//InventoryPane and WndBag: the token pouch
	public static boolean hasBagIcon( Bag bag ){
		return bag instanceof TokenPouch;
	}

	public static Image bagIcon( Bag bag ){
		return TokenPouch.icon();
	}

	//WndBag: how loaded the hero is, under the title
	public static int loadBarHeight(){
		return Burden.on() ? BurdenBar.HEIGHT : 0;
	}

	public static void addLoadBar( WndBag wnd, float width, float height ){
		if (!Burden.on()) return;
		BurdenBar load = new BurdenBar();
		load.setRect(0, 0, width, height);
		wnd.add(load);
	}

	//WndInfoCell.cellName: mirrors into the echoes and the alternate paths' gates, null for the rest
	public static String cellName( int cell ){
		String mirror = EchoMirrors.name(cell);
		return mirror != null ? mirror : ZoneGates.gateName(cell);
	}

	//WndInfoCell: the mirrors describe themselves instead of the floor
	public static String cellDesc( int cell, String desc ){
		String mirror = EchoMirrors.desc(cell);
		return mirror != null ? mirror : desc;
	}

	//WndInfoCell: how to use a well, nothing for other blobs
	public static String wellHelp( Blob blob ){
		if (!(blob instanceof WellWater)) return "";
		return "\n\n" + Messages.get(WellDecor.class, blob.landmark().name());
	}

	//WndJournal: at a pot, recipes can be tapped
	public static String recipeTapHint(){
		return Messages.get(ForkRecipes.class, "tap");
	}

	//AlchemyScene: what the hero lacks for a recipe of the guide
	public static String recipeMissing( String missing ){
		return Messages.get(ForkRecipes.class, "missing", missing);
	}

	//WndJournal: badges joined in constellations
	public static Component badgeSky(){
		return new BadgeSky();
	}

	//WndUpgrade: what summoning staffs call, and what helmets and shields do. Rows of name, before and after
	public static String[][] upgradeRows( Item item, int from, int to ){
		if (item instanceof SummonStaff){
			SummonStaff staff = (SummonStaff) item;
			return new String[][]{
					{Messages.get(staff, "minion_hp"), staff.minionHP(from), staff.minionHP(to)},
					{Messages.get(staff, "minion_damage"), staff.minionDamage(from), staff.minionDamage(to)}};
		}
		if (item instanceof Gear){
			Gear gear = (Gear) item;
			return new String[][]{
					{Messages.get(WndUpgrade.class, "blocking"), "0-" + gear.DRMax(from), "0-" + gear.DRMax(to)},
					{Messages.get(Gear.class, "effect_stat"), gear.effectStat(from), gear.effectStat(to)}};
		}
		return new String[0][];
	}

	//WndUpgrade: like resin, pact sap gives way to real upgrades. Null without sap
	public static String sapWarning( Item item ){
		if (!(item instanceof SummonStaff) || ((SummonStaff) item).sapLevels() <= 0) return null;
		return Messages.get(PactSap.class, "upgrade_warning");
	}

	//WndGame: new version and route map, above everything else
	public static ArrayList<RedButton> menuTopButtons( Window menu ){
		ArrayList<RedButton> buttons = new ArrayList<>();
		if (ForkUpdateBar.pending()) buttons.add(ForkUpdateBar.menuButton(menu));
		if (Dungeon.hero != null && RouteMap.on()) buttons.add(WndRouteMap.menuButton(menu));
		return buttons;
	}

	//WndGame: dev menu, null when it is off
	public static RedButton devButton( Window menu ){
		return DevMenu.enabled() ? DevMenu.button(menu) : null;
	}

	//WndGame: bug report, with a short name when it shares its row
	public static RedButton reportButton( Window menu, boolean sharesRow ){
		RedButton report = WndBugReport.button(menu);
		if (sharesRow) report.text(Messages.get(WndBugReport.class, "short_button"));
		return report;
	}

	//WndGame: notes of this run, null when they are off
	public static RedButton runLogButton( Window menu ){
		return ForkSettings.on(ForkSettings.Feature.RUN_LOG) ? WndRunLog.button(menu) : null;
	}

	//TitleScene: a new version has its own button, so this one always shows the changes
	public static StyledButton titleChangesButton( Chrome.Type type, String label ){
		return new StyledButton(type, label){
			@Override
			protected void onClick() {
				ChangesScene.changesSelected = ForkChanges.TAB;
				ShatteredPixelDungeon.switchNoFade( ChangesScene.class );
			}
		};
	}

	//TitleScene: bug report
	public static StyledButton titleReportButton( Chrome.Type type ){
		return new StyledButton(type, Messages.get(WndBugReport.class, "button"), 6){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndBugReport());
			}
		};
	}

	//TitleScene: new version. Only seen while there is one
	public static StyledButton titleUpdateButton( Chrome.Type type ){
		return new ForkUpdateButton(type);
	}

	//AmuletScene: its two answers
	public static String amuletUse(){
		return Messages.get(AmuletVoice.class, "use");
	}

	public static String amuletKeep(){
		return Messages.get(AmuletVoice.class, "keep");
	}

	//HeroSelectScene: the tutorial, the boss rush, the workshop and the heroes' looks, among the game options
	public static void addStartButtons( Group options, ArrayList<StyledButton> buttons ){
		StyledButton tutorial = new TutorialButton();
		options.add(tutorial);
		buttons.add(tutorial);
		if (RivalBoss.on()){
			StyledButton rush = new RushButton();
			options.add(rush);
			buttons.add(rush);
		}
		if (Workshop.on()){
			StyledButton workshop = new WndWorkshop.Button();
			options.add(workshop);
			buttons.add(workshop);
			StyledButton skins = new WndSkins.Button();
			options.add(skins);
			buttons.add(skins);
		}
	}

	//WndBlacksmith: open one more socket, take gems out without damage, and move an enchantment or glyph to another piece
	public static void addSmithButtons( Window wnd, ArrayList<RedButton> buttons ){
		if (Gem.on()){
			int cost = SmithSockets.openCost();
			buttons.add(smithButton(Messages.get(SmithSockets.class, "open", cost), cost,
					() -> GameScene.selectItem(SmithSockets.openSelector(wnd))));
			cost = SmithSockets.REMOVE_COST;
			buttons.add(smithButton(Messages.get(SmithSockets.class, "remove", cost), cost,
					() -> GameScene.selectItem(SmithSockets.removeSelector(wnd))));
		}
		int cost = SmithSockets.TRANSFER_COST;
		buttons.add(smithButton(Messages.get(SmithSockets.class, "transfer", cost), cost,
				() -> GameScene.selectItem(SmithSockets.transferSelector(wnd))));
	}

	private static RedButton smithButton( String text, int cost, Runnable onClick ){
		RedButton button = new RedButton(text, 6){
			@Override
			protected void onClick() {
				onClick.run();
			}
		};
		button.enable(Blacksmith.Quest.favor >= cost);
		return button;
	}

	//WndBlacksmith.WndReforge: what happens to the gems
	public static String reforgeNote(){
		return Gem.on() ? "\n\n" + Messages.get(SmithSockets.class, "reforge_note") : "";
	}

	//HeroSelectScene: the borrowed heroes' places are pixel art, saved with SPLASH_PIXEL texels for each pixel
	public static final int SPLASH_PIXEL = 4;

	//how many points of the screen one pixel of the place takes: whole, so that all are the same size, and enough to fill it
	public static int splashPixel( int screenHeight, int textureHeight ){
		return Math.max(1, (int)Math.ceil(screenHeight * SPLASH_PIXEL / (float)textureHeight));
	}

	//the pictures don't all have the same size: fits the one just loaded to the screen, in its middle
	public static void fitSplash( Image splash, String art ){
		Camera camera = Camera.main;
		if (art.startsWith("splashes/fork_") && splash.height > 1){
			splash.scale.set(splashPixel((int)Math.ceil(camera.height * camera.zoom), (int)splash.height) / (SPLASH_PIXEL * camera.zoom));
		} else {
			splash.scale.set(camera.height / splash.height);
		}
		splash.x = (camera.width - splash.width())/2f;
		splash.y = (camera.height - splash.height())/2f;
	}
}
