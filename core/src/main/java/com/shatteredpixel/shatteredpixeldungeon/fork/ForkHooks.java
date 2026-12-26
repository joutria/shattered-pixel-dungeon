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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Badges.Badge;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WellWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.ErrorReports;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.Killswitch;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.Rescue;
import com.shatteredpixel.shatteredpixeldungeon.fork.abyss.Abyss;
import com.shatteredpixel.shatteredpixeldungeon.fork.ai.BeastCall;
import com.shatteredpixel.shatteredpixeldungeon.fork.ai.HazardAI;
import com.shatteredpixel.shatteredpixeldungeon.fork.ai.TerrainTactics;
import com.shatteredpixel.shatteredpixeldungeon.fork.alchemy.ForkRecipes;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyOrders;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyProgress;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllySenses;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllySwap;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.AllyTree;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.Captive;
import com.shatteredpixel.shatteredpixeldungeon.fork.allies.PetFlight;
import com.shatteredpixel.shatteredpixeldungeon.fork.badges.BadgeSky;
import com.shatteredpixel.shatteredpixeldungeon.fork.badges.ForkBadges;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.ForkClasses;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.ThirdSubs;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.ArcaneWard;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.ArrowStorm;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.DeathTouch;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.ExileCry;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.ForestCall;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.LanceCharge;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.LastDrink;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.Malediction;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.RaiseHorde;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.SoulDrain;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.Starfall;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.abilities.WindStep;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.mods.ModClasses;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.time.Decay;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.time.Hours;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.time.Leap;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.time.MinuteHand;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.mods.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.fork.classes.mods.RatKingAbilities;
import com.shatteredpixel.shatteredpixeldungeon.fork.cutscene.StoryScene;
import com.shatteredpixel.shatteredpixeldungeon.fork.dev.DevMenu;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.ElementReactions;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.ElementWeakness;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.GlyphTerrain;
import com.shatteredpixel.shatteredpixeldungeon.fork.elements.WaterPotions;
import com.shatteredpixel.shatteredpixeldungeon.fork.farewell.Farewell;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Fame;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Gem;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Heirloom;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Sockets;
import com.shatteredpixel.shatteredpixeldungeon.fork.fate.Uniques;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.Burden;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.CombatStyle;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.DayNight;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.books.BorrowedSpells;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.Lantern;
import com.shatteredpixel.shatteredpixeldungeon.fork.hero.Pressure;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.Extras;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.artifacts.cursed.CupOfSuffering;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.artifacts.darkest.CloakOfSheep;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.artifacts.darkest.GoldPlatedStatue;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.artifacts.darkest.HollowRose;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.artifacts.darkest.MidasSet;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.relics.BrokenShackle;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.relics.IlsaCompass;
import com.shatteredpixel.shatteredpixeldungeon.fork.lore.Expedition;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.bags.TokenPouch;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.books.Books;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.gear.Gear;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.relics.Relic;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.restored.Blinding;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.restored.Stunning;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.restored.WaterOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.staffs.SummonStaff;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.trinkets.ForkTrinkets;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.wands.ForkWands;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.Binding;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.Charging;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.Culling;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.Initializing;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.Melding;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.weapons.ThrownMelee;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.BeastBait;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.BigFloors;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.BossLegacy;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.FloorWeather;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.FriendlyFire;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.LightSpots;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.Living;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.LootBearer;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.Masteries;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.Peaceful;
import com.shatteredpixel.shatteredpixeldungeon.fork.items.trinkets.TrinketSkill;
import com.shatteredpixel.shatteredpixeldungeon.fork.living.TrinketForge;
import com.shatteredpixel.shatteredpixeldungeon.fork.mobs.SoulEater;
import com.shatteredpixel.shatteredpixeldungeon.fork.mobs.variants.ForkVariants;
import com.shatteredpixel.shatteredpixeldungeon.fork.nods.Nods;
import com.shatteredpixel.shatteredpixeldungeon.fork.oaths.Oaths;
import com.shatteredpixel.shatteredpixeldungeon.fork.personal.Keepsake;
import com.shatteredpixel.shatteredpixeldungeon.fork.personal.Missions;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.FallenEcho;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.ForkQuests;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.PendingUse;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.PetShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.Placement;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.QuestMark;
import com.shatteredpixel.shatteredpixeldungeon.fork.quests.StartGift;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ForkOverlevel;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ForkRegions;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.RegionShop;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.RegionStrength;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ShopRepair;
import com.shatteredpixel.shatteredpixeldungeon.fork.regions.ShopRescue;
import com.shatteredpixel.shatteredpixeldungeon.fork.report.RunLog;
import com.shatteredpixel.shatteredpixeldungeon.fork.route.RouteLog;
import com.shatteredpixel.shatteredpixeldungeon.fork.route.RouteMap;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.Rush;
import com.shatteredpixel.shatteredpixeldungeon.fork.seasons.Season;
import com.shatteredpixel.shatteredpixeldungeon.fork.seasons.Seasons;
import com.shatteredpixel.shatteredpixeldungeon.fork.tutorial.Tutorial;
import com.shatteredpixel.shatteredpixeldungeon.fork.ui.ItemGrowth;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Skins;
import com.shatteredpixel.shatteredpixeldungeon.fork.workshop.Workshop;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.GasControl;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.GasControlRoom;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.LavaWalk;
import com.shatteredpixel.shatteredpixeldungeon.fork.zones.ZoneGates;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsItem;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Entry points for the one-line hooks the fork places in SPD's own files; the ones of scenes and windows are in
 * {@link ForkUi}. SPD's files only call these two classes, never the fork's systems by name, so that a change of
 * ours stays in here and an SPD update only ever conflicts on a single line.
 */
public class ForkHooks {

	//Compile-time constants, nothing here may start up a system of the fork
	public static final int NO_BAIT = BeastBait.NONE, EATING_BAIT = BeastBait.EATING;
	public static final int ALLY_STAYS = AllyOrders.STAY;

	//Gold.doPickUp: returns the amount of gold actually gained
	public static int goldPickedUp( Hero hero, int quantity ){
		return Oaths.goldMulti(quantity)
				+ GoldPlatedStatue.bonusFor(hero, quantity);
	}

	//EquipableItem.doUnequip: true if the item can't come off now (a chalice that drank from the cup of suffering)
	public static boolean staysOn( Hero hero, Item item ){
		return CupOfSuffering.staysOn(hero, item);
	}

	//EtherealChains, before pulling the hero: true if the chains won't (the prisoner's shackle is forged in)
	public static boolean chainsHoldBack( Item chains ){
		return BrokenShackle.holdsHeroBack(chains);
	}

	//EtherealChains.chainEnemy: the charge a pull costs
	public static int chainsPullCost( Item chains, Char pulled, int cost ){
		return BrokenShackle.pullCost(chains, pulled, cost);
	}

	//EtherealChains.chainEnemy, before the pull
	public static void chainsRescue( Item chains, Char pulled ){
		BrokenShackle.rescue(chains, pulled);
	}

	//EtherealChains.desc
	public static String chainsDesc( Item chains ){
		return BrokenShackle.chainsDesc(chains);
	}

	//TimekeepersHourglass: its options, with dawn or dusk added when the hourglass is full and day and night are on
	public static String[] hourglassOptions( boolean full, String stasis, String freeze ){
		if (!full || !DayNight.canTurnSky()) return new String[]{ stasis, freeze };
		return new String[]{ stasis, freeze, DayNight.turnSkyLabel() };
	}

	//TimekeepersHourglass, third option: all its charge spent
	public static void hourglassTurnsSky( Hero hero ){
		DayNight.turnSky(hero);
		hero.spendAndNext(1f);
	}

	//UnstableSpellbook.doReadEffect: true if it cast a spell from a spellbook it ate instead of reading a scroll
	public static boolean spellbookCastsStolen( UnstableSpellbook book, Hero hero ){
		return BorrowedSpells.castStolen(book, hero);
	}

	//UnstableSpellbook.desc
	public static String spellbookDesc( Item book ){
		return BorrowedSpells.desc(book);
	}

	//Hero.actPickUp, before the item is picked up: returns what is picked up instead (the Midas set turns food to gold)
	public static Item pickingUp( Hero hero, Heap heap, Item item ){
		return MidasSet.pickingUp(hero, heap, item);
	}

	//Weapon.Enchantment.randomUncommon: adds the restored enchantments to the uncommon pool
	public static void addUncommonEnchants( List<Class<?>> enchants ){
		if (ForkSettings.on(ForkSettings.Feature.OLD_ENCHANTMENTS)){
			enchants.add(Stunning.class);
			enchants.add(Blinding.class);
		}
		if (ForkSettings.on(ForkSettings.Feature.RENEWED_ENCHANTS)){
			enchants.add(Culling.class);
			enchants.add(Initializing.class);
			enchants.add(Binding.class);
		}
	}

	//Armor.Glyph.randomUncommon
	public static void addUncommonGlyphs( List<Class<?>> glyphs ){
		if (ForkSettings.on(ForkSettings.Feature.RENEWED_ENCHANTS)){
			glyphs.add(Melding.class);
			glyphs.add(Charging.class);
		}
	}

	//MagicWellRoom.paint: sometimes swaps the well for a Well of Transmutation
	public static Class<? extends WellWater> wellWater( Class<? extends WellWater> water, boolean forced ){
		if (!forced && ForkSettings.on(ForkSettings.Feature.TRANSMUTATION_WELL) && Random.Int(3) == 0){
			return WaterOfTransmutation.class;
		}
		return water;
	}

	//Dungeon.switchLevel (also runs when a saved game is loaded): makes sure the hero has the fork's trackers
	public static void levelSwitched( Hero hero ){
		if (Farewell.in()){
			Farewell.levelSwitched();
			return;
		}
		RunLog.levelSwitched();
		if (Tutorial.in()){
			Tutorial.levelSwitched(hero);
			return;
		}
		if (hero.buff(Pressure.class) == null) Buff.affect(hero, Pressure.class);
		if (hero.buff(DayNight.class) == null) Buff.affect(hero, DayNight.class);
		if (hero.buff(Burden.class) == null) Buff.affect(hero, Burden.class);
		TokenPouch.check(hero);
		hero.viewDistance = DayNight.heroSight(hero);
		Oaths.levelSwitched();
		PetFlight.comeBack();
		AllyOrders.checkCells();
		Captive.checkFreed();
		StartGift.check(hero);
		Fame.check(hero);
		Extras.levelSwitched(hero);
		Missions.levelSwitched(hero);
		IlsaCompass.check(hero);
		Expedition.levelSwitched();
	}

	//GameScene.restoreWindows: the screen was remade (turned, resized). Windows made on the spot don't come back,
	//so what they were asking is offered again or given back
	public static void windowsRestored( GameScene scene ){
		if (scene.choosing()) return;
		Oaths.levelSwitched();
		BossLegacy.windowLost();
		PendingUse.giveBack();
		Missions.windowsRestored();
	}

	//Dungeon.saveAll, after the run and its floor are written
	public static void saved(){
		Heirloom.saved();
		Rescue.saved();
	}

	// *** Killswitch: endless loops, stuck turns and frames, overflows (fork/report/Killswitch) ***

	//Actor.process, around each turn
	public static void acting( Actor actor ){
		Killswitch.acting(actor);
	}

	public static void acted( Actor actor, float now ){
		Killswitch.acted(actor, now);
	}

	//Actor.process, while the turns wait for a sprite to finish moving (null when they stop waiting)
	public static void waitingFor( CharSprite sprite ){
		Killswitch.waitingFor(sprite);
	}

	//GameScene's actor thread ended with this error: true if the killswitch took it
	public static boolean actorThreadStopped( Error e ){
		return Killswitch.actorThreadStopped(e);
	}

	//GameScene, Dungeon.saveAll: after a stop the turns don't start again and nothing saves over the last normal save
	public static boolean killswitchTripped(){
		return Killswitch.tripped();
	}

	//ShatteredPixelDungeon
	public static void appStarted(){
		Killswitch.startWatchdog();
	}

	public static void frameStarted(){
		Killswitch.frameStarted();
	}

	public static void frameEnded(){
		Killswitch.frameEnded();
	}

	public static void appPaused( boolean paused ){
		Killswitch.paused(paused);
	}

	public static void renderStopped( VirtualMachineError e ){
		Killswitch.renderStopped(e);
	}

	//ShatteredPixelDungeon.logException: an error the game caught
	public static void errorReported( Throwable t ){
		RunLog.errorReported(t);
		ErrorReports.caught(t);
	}

	//WndError: an error message shown to the player
	public static void errorShown( String message ){
		ErrorReports.shown(message);
	}

	//Dungeon.deleteGame
	public static void gameDeleted( int slot ){
		Rescue.gameDeleted(slot);
	}

	//GameScene, first visit to a floor: announce the fork's floor feelings
	public static void floorEntered(){
		if (Farewell.in()){
			Farewell.floorEntered();
			return;
		}
		if (Tutorial.in()){
			Tutorial.floorEntered();
			return;
		}
		StoryScene.floorEntered();
		ForkFeelings.announce();
		Extras.floorEntered();
		ThirdSubs.slippedIn(Dungeon.hero, true);
		ModClasses.floorEntered(Dungeon.hero);
		Heirloom.announce();
		Living.floorEntered();
		Keepsake.floorEntered();
	}

	//Hero.damage, after damage is applied
	public static void heroDamaged( Hero hero, int damage, Object src ){
		RunLog.damaged(hero, src);
		CupOfSuffering.ownWounds(hero, damage);
		Oaths.shieldHit(hero);
		if (damage <= 0) return;
		Oaths.heroDamaged(damage);
		Oaths.afterDamage(hero);
		Keepsake.damaged(hero);
		Pressure p = hero.buff(Pressure.class);
		if (p == null || src instanceof Pressure || src instanceof Hunger) return;
		float amount = src instanceof Char ? 1f : 0.5f;
		if (damage >= hero.HT * 0.15f) amount += 4f;
		//hit by something you couldn't see coming
		if (src instanceof Char && ((Char) src).sprite != null && !((Char) src).sprite.visible) amount += 5f;
		p.add(amount);
	}

	//Hero.attackSkill and Hero.defenseSkill: nervous heroes fight a little worse
	public static float heroCombatMulti( Hero hero ){
		Pressure p = hero.buff(Pressure.class);
		return p == null ? 1f : p.combatMulti();
	}

	//Hunger.satisfy: eating calms you down
	public static void ateFood( Char ch, float energy ){
		if (ch instanceof Hero && energy > 0) ForkClasses.ate((Hero) ch);
		if (ch instanceof Hero && energy > 0) Keepsake.ate();
		Pressure p = ch.buff(Pressure.class);
		if (p != null && energy > 0) p.add(-Math.min(20f, energy / 15f));
		if (ch instanceof Hero && energy > 0) Oaths.ate();
	}

	//Mob.die, before anything else
	public static void mobDied( Mob mob, Object cause ){
		RunLog.mobDied(mob, cause);
		AllyProgress.mobDied(mob, cause);
		ForkClasses.mobDied(mob, cause);
		ThirdSubs.mobDied(mob, cause);
		Gear.mobDied(mob, cause);
		MidasSet.mobDied(mob);
		Fame.mobDied(mob);
		RouteLog.mobDied(mob);
		Extras.mobDied(mob, cause);
		Keepsake.mobDied(mob);
		Relic.onMobDeath(mob, cause);
		SoulEater.soulReleased(mob);
		gemDrop(mob, cause);
		if (cause != Chasm.class){
			Uniques.mobDied(mob);
		}
		QuestMark mark = mob.buff(QuestMark.class);
		if (mark != null) mark.onDeath();
		ZoneGates.KeyBearer bearer
				= mob.buff(ZoneGates.KeyBearer.class);
		if (bearer != null) bearer.onDeath(cause == Chasm.class);
		Oaths.bossKilled(mob);
		Oaths.mobKilled(mob);
		Living.mobDied(mob, cause);
		if (mob.alignment == Char.Alignment.ENEMY && Oaths.bestiaryBonus() > 0){
			Bestiary.countEncounter(mob.getClass());
		}
		if (mob.alignment == Char.Alignment.ENEMY && Dungeon.hero != null){
			Pressure p = Dungeon.hero.buff(Pressure.class);
			if (p != null && Dungeon.level.distance(mob.pos, Dungeon.hero.pos) <= 8) p.add(-2f);
		}
	}

	//Mob.destroy: also runs for enemies that leave without dying; both do nothing the second time
	public static void mobGone( Mob mob ){
		AllyProgress.gone(mob);
		QuestMark mark = mob.buff(QuestMark.class);
		if (mark != null) mark.onDeath();
		ZoneGates.KeyBearer bearer
				= mob.buff(ZoneGates.KeyBearer.class);
		if (bearer != null) bearer.onDeath(false);
	}

	//about 1 in 100 enemies drops a gem
	private static void gemDrop( Mob mob, Object cause ){
		if (!Gem.on() || mob.alignment != Char.Alignment.ENEMY) return;
		if (Dungeon.level == null || cause == Chasm.class) return;
		if (Random.Float() < Gem.DROP_CHANCE
				|| (Char.hasProp(mob, Char.Property.MINIBOSS) && Random.Int(2) == 0)){
			boolean boss = Char.hasProp(mob, Char.Property.MINIBOSS) || Char.hasProp(mob, Char.Property.BOSS);
			Dungeon.level.drop(Gem.randomGem(
					Gem.randomGrade(boss)), mob.pos).sprite.drop();
		}
	}

	//Weapon.info and Armor.info: a line for a set gem
	public static String itemInfo( Item item ){
		return ThrownMelee.info(item)
				+ Decay.info(item)
				+ Leap.info(item)
				+ Gem.info(item);
	}

	//Char.stealth: terrain, darkness and lanterns change how easily the hero is noticed
	public static float stealth( Char ch, float stealth ){
		if (ch instanceof Hero) stealth += ForkClasses.stealthBonus((Hero) ch);
		if (ch instanceof Hero) stealth += Keepsake.stealth();
		if (!(ch instanceof Hero) || Dungeon.level == null || ch.pos < 0) return stealth;
		stealth += FloorWeather.stealth() + LightSpots.stealth(ch);
		if (!ForkSettings.on(ForkSettings.Feature.STEALTH_LANTERN)) return stealth;
		int t = Dungeon.level.map[ch.pos];
		if (t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) stealth += 2;
		boolean lit = Lantern.lit(ch) || ch.buff(Light.class) != null || LightSpots.lit(ch);
		if (Lantern.lit(ch)) stealth -= 3;
		else if (!lit && DayNight.isNight()) stealth += 1;
		stealth += Oaths.stealth(lit);
		return stealth;
	}

	//Hero.attackProc: the third blessing makes weapons holy
	public static int heroAttackProc( Hero hero, Char enemy, int damage ){
		damage = Relic.holyBonus(hero, enemy, damage);
		damage = Gear.attackProc(hero, enemy, damage);
		damage = Masteries.attackProc(hero, enemy, damage);
		damage = Oaths.riposte(hero, damage);
		damage = ForkClasses.attackProc(hero, enemy, damage);
		damage = ThirdSubs.attackProc(hero, enemy, damage);
		damage = Uniques.attackProc(hero, enemy, damage);
		damage = Extras.attackProc(hero, enemy, damage);
		damage = Keepsake.attackProc(hero, damage);
		damage = CloakOfSheep.ambush(hero, damage);
		return Gem.attackProc(hero, enemy, damage);
	}

	//Hero.damage, before anything is applied: perks that soften damage
	public static int heroIncomingDamage( Hero hero, int dmg, Object src ){
		RunLog.beforeDamage(hero);
		Oaths.beforeHit(hero);
		dmg = Oaths.incomingDamage(hero, dmg, src);
		dmg = Gear.incomingDamage(hero, dmg, src);
		dmg = Masteries.incomingDamage(hero, dmg, src);
		dmg = ForkClasses.incomingDamage(hero, dmg, src);
		dmg = ThirdSubs.incomingDamage(hero, dmg);
		dmg = Uniques.incomingDamage(hero, dmg, src);
		dmg = Extras.incomingDamage(hero, dmg, src);
		dmg = Keepsake.incomingDamage(hero, dmg, src);
		return Gem.incomingDamage(hero, dmg, src);
	}

	//Hero.rest
	public static void heroRested( Hero hero ){
		Oaths.rested(hero);
		ForkClasses.rested(hero);
		AllyOrders.heroRested(hero);
	}

	//Potion.drink, Scroll.execute (read) and Wand.wandUsed: oaths that forbid them
	public static void potionDrunk( Item potion ){
		if (potion instanceof PotionOfHealing) Oaths.drankHealing();
		Keepsake.potionDrunk();
	}

	public static void scrollRead( Item scroll ){
		Oaths.readScroll();
		if (Dungeon.hero != null) ModClasses.scrollRead(Dungeon.hero);
		ThirdSubs.scrollRead(scroll);
		Keepsake.scrollRead();
	}

	public static void wandZapped( Item wand ){
		Oaths.zappedWand();
	}

	//Item.storeInBundle / restoreFromBundle: fork data that rides along with an item
	public static void storeItem( Item item, Bundle bundle ){
		Relic.store(item, bundle);
		CupOfSuffering.store(item, bundle);
		BrokenShackle.store(item, bundle);
		BorrowedSpells.store(item, bundle);
		Gem.store(item, bundle);
		Heirloom.store(item, bundle);
	}

	public static void restoreItem( Item item, Bundle bundle ){
		Relic.restore(item, bundle);
		CupOfSuffering.restore(item, bundle);
		BrokenShackle.restore(item, bundle);
		BorrowedSpells.restore(item, bundle);
		Gem.restore(item, bundle);
		Heirloom.restore(item, bundle);
	}

	//MeleeWeapon/Armor actions and execute: take a gem out by hand
	public static void socketActions( Hero hero, Item item, ArrayList<String> actions ){
		if (Gem.canUnsocket(hero, item)){
			actions.add(Gem.AC_UNSOCKET);
		}
		if (Gem.canSocketInto(hero, item)){
			actions.add(Gem.AC_SOCKET_GEM);
		}
		Decay.actions(hero, item, actions);
	}

	public static void socketExecute( Hero hero, Item item, String action ){
		if (action.equals(Gem.AC_SOCKET_GEM)
				&& Gem.canSocketInto(hero, item)){
			Gem.socketInto(hero, item);
		}
		if (action.equals(Gem.AC_UNSOCKET)
				&& Gem.canUnsocket(hero, item)){
			Gem.unsocketWindow(item);
		}
		Decay.execute(hero, item, action);
	}

	//ScrollOfTransmutation.changeItem (also the Water of Transmutation): gems follow the item
	public static void transmuted( Item from, Item to ){
		if (to != null && to != from) Sockets.transfer(from, to);
		Decay.copyWear(from, to);
		if (from instanceof SummonStaff && to instanceof SummonStaff){
			((SummonStaff) to).copySap((SummonStaff) from);
		}
	}

	//a transmuted gem becomes another kind of the same grade
	public static Item transmuteGem( Item item ){
		Gem g = (Gem) item;
		Gem.Kind k;
		do {
			k = Random.element(Gem.Kind.values());
		} while (k == g.kind());
		return Gem.make(k, g.grade);
	}

	//WndBlacksmith reforge: the destroyed item's gems and opened socket move to the kept one
	public static void reforged( Item kept, Item destroyed ){
		int back = Sockets.transfer(destroyed, kept);
		if (Sockets.used(kept) > 0 && back == 0
				&& Gem.on()){
			GLog.i(Messages.get(Sockets.class, "reforged"));
		}
	}

	//Belongings.Backpack.capacity: slots past the free ones slow the hero down, see Burden.
	//Also the potion, scroll, seed and wand bags and the token pouch, which grow by the same and weigh nothing
	public static int extraBackpackSlots(){
		return Burden.on() ? Burden.EXTRA_SLOTS : 0;
	}

	// *** Several systems at the same point. The order inside each one matters: change it only on purpose ***

	//Dungeon.init, with the other quests
	public static void resetRun(){
		ForkQuests.reset();
		ForkRegions.newRun();
	}

	//Dungeon.init, once there is a hero: the runs that start on floors of their own
	public static void runStarted(){
		Tutorial.newRun();
		Rush.newRun();
		Workshop.newRun();
		Farewell.newRun();
	}

	//InterlevelScene: are we in one of those runs, or before the dungeon?
	public static boolean ownStart(){
		return Rush.in() || Workshop.in() || Tutorial.in() || Farewell.in();
	}

	//Dungeon.saveGame and loadGame: fork quests
	public static void storeQuests( Bundle quests ){
		ForkQuests.store(quests);
	}

	public static void restoreQuests( Bundle quests ){
		ForkQuests.restore(quests);
	}

	public static void resetQuests(){
		ForkQuests.reset();
	}

	//Belongings.contains: learned abilities count as the hero's, though they are in no bag
	public static boolean knows( Hero hero, Item item ){
		return com.shatteredpixel.shatteredpixeldungeon.fork.skills.Skills.knows(hero, item);
	}

	//Dungeon.loadGame, once there is a hero: a scroll or potion whose choice was never made
	//and the abilities that were items in a pouch
	public static void heroLoaded(){
		com.shatteredpixel.shatteredpixeldungeon.fork.skills.Skills.adopt(Dungeon.hero);
		PendingUse.giveBack();
	}

	//Dungeon.shopOnLevel, outside of SPD's own floors: the new regions have a shop on their first floor
	public static boolean shopOnBranch( int depth, int branch ){
		if (ForkRegions.isRegionBranch(branch)) return ForkRegions.floorOf(depth) == 1;
		if (Abyss.is(branch)) return Abyss.shop(depth);
		return false;
	}

	//Dungeon.interfloorTeleportAllowed: no skipping floors out of the new regions
	public static boolean noTeleport(){
		return Abyss.in() || ForkRegions.inRegion();
	}

	//Dungeon.switchLevel, before anything looks at the floor: shops missed by older saves, characters in the way and
	//locks without a solution, torches, daylight and frozen water, and the stairs taken for the route map
	public static void floorSwitched( Level level ){
		ShopRepair.onSwitch(level);
		Placement.onSwitch(level);
		Living.onSwitch(level);
		RouteMap.onSwitch(level);
	}

	//Dungeon.findPassable: enemies avoid harmful blobs, and lava is no obstacle if fire can't hurt you
	public static void modifyPassable( Char ch, boolean[] passable ){
		HazardAI.modifyPassable(ch, passable);
		LavaWalk.modifyPassable(ch, passable);
	}

	//InterlevelScene.descend and ascend: allies follow you through the new regions and alternate paths
	public static boolean forkTrip( LevelTransition transition ){
		return ForkRegions.isRegionTrip(transition) || ForkWorld.zoneTrip(transition);
	}

	//InterlevelScene.fall: the branch under this floor. A new region's last floor leads back to SPD's
	public static int fallBranch(){
		if (ForkRegions.isRegionBranch(Dungeon.branch) && ForkRegions.floorOf(Dungeon.depth) == 5) return 0;
		return ForkWorld.fallBranch();
	}

	//RegularLevel.initRooms: the Tamer's pet shop, on her floor of the main path
	public static void addPetShop( ArrayList<Room> rooms ){
		if (Dungeon.branch == 0
				&& ForkQuests.present(ForkQuests.Npc.TAMER)
				&& Dungeon.depth == ForkQuests.get("floor_tamer")){
			rooms.add(new PetShopRoom());
		}
	}

	//RegularLevel.initRooms: a floor with a toxic gas room also has the controls that shut it off
	public static void specialRoomAdded( Room room, ArrayList<Room> rooms ){
		if (room instanceof ToxicGasRoom && GasControl.on()) rooms.add(new GasControlRoom());
	}

	//ToxicGasRoom.ToxicVent: shut off for good from the floor's control room
	public static String ventName( ToxicGasRoom.ToxicVent vent, String name ){
		return GasControl.closedVent(vent) ? Messages.get(GasControl.class, "vent_name") : name;
	}

	public static String ventDesc( ToxicGasRoom.ToxicVent vent, String desc ){
		return GasControl.closedVent(vent) ? Messages.get(GasControl.class, "vent_desc") : desc;
	}

	//ShopRoom.generateItems: themed stock in the new regions, a helmet or shield, a spellbook or some rope
	public static void shopStock( ArrayList<Item> items ){
		items.addAll(RegionShop.themedStock());
		Gear.stock(items);
		Extras.stock(items);
	}

	//Shopkeeper.sellPrice: fame and rescued shopkeepers
	public static int shopPrice( int price ){
		return ShopRescue.price(Fame.price(price));
	}

	//Door.enter: the crawler slips out of sight
	public static void doorEntered( int cell ){
		if (Dungeon.hero != null && Dungeon.hero.pos == cell) ThirdSubs.slippedIn(Dungeon.hero, false);
	}

	//WellWater.affectCell: the Well of Transmutation too
	public static Class<?>[] wells( Class<?>... spd ){
		Class<?>[] all = Arrays.copyOf(spd, spd.length + 1);
		all[spd.length] = WaterOfTransmutation.class;
		return all;
	}

	//Notes.Landmark.desc
	public static String transmutationWellDesc(){
		return Messages.get(WaterOfTransmutation.class, "desc");
	}

	//Hero.updateHT: fame, the emerald Dongfus and health given to the trinket forge
	public static float healthMulti( Hero hero, float multi ){
		multi *= Fame.healthMulti(hero);
		multi *= Nods.healthMulti(hero);
		multi *= TrinketForge.healthMulti(hero);
		return multi;
	}

	//Hero.attackSkill: pressure, borrowed classes and weapon masteries
	public static float accuracy( Hero hero, Char target, KindOfWeapon wep, float accuracy ){
		accuracy *= heroCombatMulti(hero);
		accuracy *= ForkClasses.accuracyMulti(hero, target, wep);
		accuracy *= Masteries.accuracyMulti(wep);
		accuracy *= Hours.accuracyMulti(hero, target, wep);
		return accuracy;
	}

	//Hero.defenseSkill: pressure, shields and sets, a full backpack, mushrooms and borrowed classes
	public static float evasion( Hero hero, float evasion ){
		evasion *= heroCombatMulti(hero);
		evasion *= Gear.evasionMulti(hero);
		evasion *= Burden.evasionMulti(hero);
		evasion *= Nods.evasionMulti(hero);
		evasion *= ForkClasses.evasionMulti(hero);
		return evasion;
	}

	//Hero.speed: scouts, sets, a full backpack and pieces of cacao
	public static float speed( Hero hero, float speed ){
		speed *= ForkClasses.speedMulti(hero);
		speed *= Gear.speedMulti(hero);
		speed *= Burden.speedMulti(hero);
		speed *= Nods.speedMulti(hero);
		return speed;
	}

	//Hunger.act: slower hunger for bigger floors, faster with a full backpack
	public static float hungerDelay( Hero hero, float delay ){
		delay /= Living.hungerMulti();
		delay /= Burden.hungerMulti(hero);
		return delay;
	}

	//Hero.reallyDie: heirlooms, and the echo that remembers its killer
	public static void heroDied( Object cause ){
		Heirloom.heroDied(Dungeon.hero);
		FallenEcho.heroDied(cause);
	}

	//HeroClass.isAvailable: borrowed classes can be hidden from hero select with their switch
	public static boolean classAvailable( HeroClass cls ){
		return !ForkClasses.isForkClass(cls) || ForkClasses.on(cls);
	}

	//HeroClass.armorAbilities, for the borrowed classes: each has its own, changed by its subclass
	public static ArmorAbility[] armorAbilities( HeroClass cls ){
		switch (cls){
			case SORCERESS:
				return new ArmorAbility[]{new Starfall(), new Malediction(), new ArcaneWard()};
			case EXILE:
				return new ArmorAbility[]{new LanceCharge(), new ExileCry(), new LastDrink()};
			case NECROMANCER:
				return new ArmorAbility[]{new RaiseHorde(), new SoulDrain(), new DeathTouch()};
			case ELF:
				return new ArmorAbility[]{new ArrowStorm(), new ForestCall(), new WindStep()};
			default:
				return ModClasses.armorAbilities(cls);
		}
	}

	//ClassArmor.Charger.act: royal whim
	public static void classArmorCharging( Char owner, float charge ){
		RatKingAbilities.RoyalWhim.check((Hero) owner, charge);
	}

	//Belongings.getBags: the token pouch goes last, so that the others keep their place and their key
	public static void sortBags( ArrayList<Bag> bags ){
		for (int i = 1; i < bags.size() - 1; i++){
			if (bags.get(i) instanceof TokenPouch){
				bags.add(bags.remove(i));
				break;
			}
		}
	}

	//Char.interact: captives, herds and truces; true if that was all
	public static boolean interacted( Char self, Char c ){
		return Captive.interact(self, c) || Peaceful.interact(self, c);
	}

	//Char.attack, once the damage is rolled: ally levels and gear, dwarven crown, enemies that use a weapon they
	//found, light and winter
	public static float attackDamage( Char attacker, Char enemy, float dmg ){
		dmg *= AllyProgress.damageMulti(attacker);
		if (attacker.alignment == Char.Alignment.ALLY) dmg *= Gear.allyDamage();
		dmg = LootBearer.damage(attacker, dmg);
		dmg *= Living.damageMulti(attacker, enemy);
		dmg = Hours.attackDamage(attacker, dmg);
		return dmg;
	}

	//Char.damage, before anything is applied: ally levels and gear, summoner set, enemies that wear an armor they found
	public static int charIncomingDamage( Char ch, int dmg, Object src ){
		dmg = AllyProgress.incomingDamage(ch, dmg, src);
		dmg = Gear.allyIncoming(ch, dmg);
		dmg = LootBearer.armor(ch, dmg, src);
		Hours.Stopped.struck(ch, dmg);
		return dmg;
	}

	//Char.damage, with the resistances: elemental weaknesses, and daylight hurts the undead
	public static float resistedDamage( Char ch, Object src, float damage ){
		damage *= ElementWeakness.multiplier(ch, src);
		damage *= Living.takenMulti(ch, src);
		return damage;
	}

	//AscensionChallenge.statModifier: enemies you have outgrown get tougher, and so do those of deeper regions,
	//the Abyss and the boss rush
	public static float statMulti( Char ch ){
		return ForkOverlevel.withRegion(ch) * Abyss.mult(ch) * Rush.mult(ch) * Workshop.mult(ch);
	}

	//Mob.act: special enemies step out of hazards or run for water when burning, and allies leave the lava. -1 for no step
	public static int hazardStep( Mob mob ){
		int step = HazardAI.escapeStep(mob);
		return step != -1 ? step : LavaWalk.escapeStep(mob);
	}

	//Mob.act: an enemy zaps the wand it picked up, or uses the terrain against the hero. True if that was its turn
	public static boolean mobActed( Mob mob ){
		return LootBearer.tryZap(mob) || TerrainTactics.tryAct(mob);
	}

	//Mob.damage: cunning beasts call for help when badly hurt, and peaceful enemies fight back
	public static void mobDamaged( Mob mob, Object src ){
		BeastCall.afterDamage(mob);
		Living.mobDamaged(mob, src);
		Seasons.mobDamaged(mob, src);
	}

	//DirectableAlly: SPD's own ways of giving orders
	public static void allySentTo( Mob ally, int cell ){
		AllyOrders.directed(ally, AllyOrders.Order.GOTO, cell, null);
	}

	public static void allyFollows( Mob ally ){
		AllyOrders.directed(ally, AllyOrders.Order.FOLLOW, -1, null);
	}

	public static void allyAttacks( Mob ally, Char target ){
		AllyOrders.directed(ally, AllyOrders.Order.ATTACK, -1, target);
	}

	//DirectableAlly.clearDefensingPos: explorers keep exploring on the next floor
	public static void allyReleased( Mob ally ){
		if (AllyOrders.orderOf(ally) != AllyOrders.Order.ROAM) allyFollows(ally);
	}

	//Weapon.Enchantment.genericProcChanceMultiplier: scribe, and the weaker blows of combat styles
	public static float enchantMulti( Char attacker, float multi ){
		multi *= ThirdSubs.procMulti(attacker);
		multi *= CombatStyle.procMulti(attacker);
		return multi;
	}

	//Wand.Charger.recharge: helmets and sets, and the knotted rope
	public static float wandRecharge( Char owner, float charge ){
		charge *= Gear.wandRecharge(owner);
		charge *= Nods.wandRecharge(owner);
		return charge;
	}

	//Trinket and its kinds: the one that works for the hero, in the backpack or already an ability
	public static <T extends Trinket> T trinket( Class<T> type ){
		return TrinketSkill.working(type);
	}

	//Trinket.collect: at its highest level it is learnt instead
	public static boolean learnTrinket( Trinket trinket, Bag container ){
		return TrinketSkill.learn(trinket, container);
	}

	//Trinket.info: what its last upgrade will do
	public static String trinketHint( Trinket trinket ){
		return TrinketSkill.hint(trinket);
	}

	//Rankings: the trinkets that became abilities are saved with the backpack's
	public static List<Trinket> learnedTrinkets( Hero hero ){
		return TrinketSkill.all(hero);
	}

	//WndRanking: from the backpack, or learnt while the ranking was loading
	public static Trinket rankedTrinket( Hero hero ){
		Trinket trinket = hero.belongings.getItem(Trinket.class);
		if (trinket != null) return trinket;
		List<Trinket> learned = TrinketSkill.all(hero);
		return learned.isEmpty() ? null : learned.get(0);
	}

	//Trinket: the trinket forge took away its drawback
	public static boolean reforged( Trinket trinket ){
		return TrinketForge.hasDrawback(trinket);
	}

	public static ItemSprite.Glowing reforgedGlow(){
		return TrinketForge.GLOW;
	}

	public static String reforgedStats( Trinket trinket ){
		return TrinketForge.stats(trinket);
	}

	//Potion.splash: potions put out fire and torches
	public static void douse( int cell ){
		WaterPotions.douse(cell);
		LightSpots.douse(cell);
	}

	//AlchemyScene.populate: never melt worn gear, and what a recipe of the guide asks for
	public static void recipeChoices( Item wanted, ArrayList<Item> found, boolean fromGuide ){
		ForkRecipes.skipWorn(found);
		if (fromGuide) ForkRecipes.choose(wanted, found);
	}

	//ScrollOfTransmutation: gems, helmets and shields
	public static boolean transmutesItself( Item item ){
		return item instanceof Gem || item instanceof Gear;
	}

	//ScrollOfTransmutation: a class's own weapon that nothing could replace
	public static boolean keepsShape( Item item ){
		return item instanceof MinuteHand;
	}

	public static boolean canTransmute( Item item ){
		return !(item instanceof Gem) || Gem.on();
	}

	public static Item transmute( Item item ){
		return item instanceof Gem ? transmuteGem(item) : Gear.transmute((Gear) item);
	}

	// *** The run, its floors and the way through them ***

	//Dungeon.newLevel: barrels, oil, floor feelings, creatures and loot of the fork
	public static void decorate( Level level ){
		ForkFloor.decorate(level);
	}

	//StandardRoom.createRoom: the fork's own rooms for SPD's regions, null for SPD's choice
	public static com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom standardRoom(){
		return com.shatteredpixel.shatteredpixeldungeon.fork.underground.UndergroundRooms.create();
	}

	//Dungeon.newLevel: the floors of the branches that SPD doesn't have
	public static Level branchLevel( int depth, int branch ){
		return ForkWorld.branchLevel(depth, branch);
	}

	//Dungeon.switchLevel: an alternate path's stairs back up
	public static int linkCell( Level level ){
		return ForkWorld.linkCell(level);
	}

	//Dungeon.loadLevel and PrisonBossLevel: newer stairs on saved floors
	public static void retrofit( Level level ){
		ForkWorld.retrofit(level);
	}

	//Level.create: branches that are floors of the descent, with their own food and upgrades
	public static boolean onDescent(){
		return ForkWorld.onDescent();
	}

	//Level, CavesLevel and CityLevel.activateTransition: side areas; true if the fork took care of it
	public static boolean activateTransition( Hero hero, LevelTransition transition ){
		return ForkWorld.activate(hero, transition);
	}

	//Hero.actTransition: ways that can't be taken now
	public static boolean transitionClosed( LevelTransition transition ){
		return ForkWorld.closed(transition);
	}

	//LevelTransition: stairs through the new regions
	public static void remapTransition( LevelTransition t ){
		ForkRegions.remap(t);
	}

	//InterlevelScene: places where SPD's texts about its regions make no sense
	public static boolean noIntro( int branch ){
		return regionBranch(branch) || branch == Workshop.BRANCH;
	}

	//Dungeon.bossLevel: is that branch one of the new regions?
	public static boolean regionBranch( int branch ){
		return ForkRegions.isRegionBranch(branch);
	}

	//tilemaps, rooms and particles: the SPD depth whose looks and room lists this floor uses
	public static int visualDepth(){
		return ForkRegions.visualDepth();
	}

	//Dungeon.posNeeded, souNeeded and asNeeded: every region, old or new, is a floor set of its own
	public static int dropDepth(){
		return ForkRegions.dropDepth();
	}

	//wherever the player reads the floor number: floors counted with the new regions
	public static int displayDepth(){
		return ForkRegions.displayDepth();
	}

	public static int displayDepth( int depth, int branch ){
		return ForkRegions.displayDepth(depth, branch);
	}

	//Rankings, GamesInProgress and CustomNoteButton: the same for the deepest floor
	public static int deepestShown(){
		return ForkRegions.deepestShown();
	}

	//Notes: the new regions share depths with SPD's floors
	public static int noteDepth(){
		return ForkRegions.noteDepth();
	}

	//Dungeon.preview: floors counted with the new regions
	public static void previewRun( GamesInProgress.Info info,
			Bundle bundle, int branch, int[] generated ){
		ForkRegions.preview(info, bundle, branch, generated);
	}

	//InterlevelScene: the new regions have texts of their own, null for the rest
	public static String regionIntro( LevelTransition t ){
		if (Workshop.starting()) return Messages.get(Workshop.class, "intro");
		return ForkRegions.intro(t);
	}

	//InterlevelScene: the picture behind the text, null for that of the region
	public static String loadingArt(){
		return Workshop.starting() || Dungeon.hero != null && Workshop.in() ? "splashes/workshop.jpg" : null;
	}

	//InterlevelScene: SPD's first text waits until the hero goes into the dungeon
	public static boolean farewellNext(){
		return Farewell.next();
	}

	//InterlevelScene.fall: the depth under this floor
	public static int fallTarget( int depth, int branch ){
		return ForkRegions.fallTarget(depth, branch);
	}

	//Dungeon.fail and Dungeon.win: run log
	public static void runFinished( boolean win, Object cause ){
		RunLog.finished(win, cause);
	}

	//whatever heals the hero: run log
	public static void healed( Char ch, String source, int amount ){
		RunLog.healed(ch, source, amount);
	}

	//Dungeon.observe: you always see seasoned allies
	public static void observe( Level level ){
		AllySenses.observe(level);
	}

	//Level.updateFieldOfView: the same for their surroundings
	public static void mindVision( Level level, boolean[] heroMindFov ){
		AllySenses.mindVision(level, heroMindFov);
	}

	//Trap.trigger: the cacao race
	public static void trapTriggered( int cell ){
		Nods.trapTriggered(cell);
	}

	//SecretRoom.secretsForFloor: suspicious key
	public static int addSecrets(){
		return ForkTrinkets.extraSecrets();
	}

	//RegularPainter: suspicious key
	public static boolean hideDoor(){
		return ForkTrinkets.hideDoor();
	}

	//RegularLevel: bigger floors
	public static int bigFloorRooms( int standards, Level.Feeling feeling ){
		return BigFloors.rooms(standards, feeling);
	}

	public static int bigFloorMobs( int limit ){
		return BigFloors.mobs(limit);
	}

	public static int bigFloorItems( int items ){
		return BigFloors.items(items);
	}

	//HighGrass.trample: seed harvest
	public static float grassSeedMulti( Char ch ){
		return ForkClasses.grassSeedMulti(ch);
	}

	//Blob.act: gas explosions, oil, steam and ice
	public static void blobTicked( Blob blob ){
		ElementReactions.afterTick(blob);
	}

	// *** Hero ***

	//Badges and SurfaceScene: classes SPD has no badges or avatar for
	public static boolean isForkClass( HeroClass cls ){
		return ForkClasses.isForkClass(cls);
	}

	//HeroClass.isUnlocked, for the borrowed classes
	public static boolean classUnlocked( HeroClass cls ){
		return ForkClasses.on(cls);
	}

	//HeroClass.initHero, for the borrowed classes
	public static void initClass( Hero hero ){
		ForkClasses.initHero(hero);
	}

	//HeroClass.subClasses: third subclasses
	public static HeroSubClass[] subClasses( HeroClass cls, HeroSubClass[] all ){
		return ThirdSubs.offered(cls, all);
	}

	//HeroSubClass descriptions: combat styles
	public static String subclassInfo( HeroSubClass sub ){
		return CombatStyle.subclassInfo(sub);
	}

	//Hero.pointsInTalent, for talents the hero doesn't have: 0 for all but the rat king
	public static int talentPoints( Hero hero, Talent t ){
		return RatKing.points(hero, t);
	}

	//Talent.onTalentUpgraded: royal talents stand for others
	public static void talentUpgraded( Hero hero, Talent royal ){
		RatKing.talentUpgraded(hero, royal);
	}

	//Talent.initSubclassTalents: rat king
	public static HeroSubClass talentSubclass( Hero hero ){
		return RatKing.talentSub(hero);
	}

	//TengusMask: rat king
	public static HeroSubClass firstCrown( HeroSubClass way ){
		return RatKing.firstCrown(way);
	}

	//Talent.onPotionUsed: venom residue
	public static void potionUsed( Hero hero ){
		ForkClasses.potionUsed(hero);
	}

	//Talent.onItemCollected: alchemist's eye
	public static void itemCollected( Hero hero, Item item ){
		ForkClasses.itemCollected(hero, item);
	}

	//ScrollOfMetamorphosis: which classes and talents it may offer
	public static boolean metamorphClass( HeroClass cls ){
		return ForkClasses.metamorphClass(cls);
	}

	public static boolean metamorphTalent( Hero hero, Talent talent ){
		return ForkClasses.metamorphTalent(hero, talent);
	}

	//VaultMirror, ClassArmor and RemainsItem: what the borrowed classes get
	public static Item classReward( HeroClass cls ){
		return ForkClasses.mirrorReward(cls);
	}

	public static ClassArmor classArmor( HeroClass cls ){
		return ForkClasses.classArmor(cls);
	}

	public static RemainsItem classRemains( HeroClass cls ){
		return ForkClasses.remains(cls);
	}

	//Hero.defenseVerb: riposte perk
	public static void dodged( Hero hero ){
		Oaths.dodged(hero);
	}

	//Hero.drRoll: helmet and shield
	public static int armorBonus( Hero hero, int dr ){
		return Gear.armorBonus(hero, dr);
	}

	//Hero.damageRoll: is this one of the weaker blows of a combat style?
	public static boolean extraBlow(){
		return CombatStyle.extraBlow();
	}

	//Hero.onAttackComplete: combat styles
	public static boolean heroAttack( Hero hero, Char enemy ){
		Hours.blowStarted(hero);
		return CombatStyle.attack(hero, enemy);
	}

	//Hero.spend: the ochre Dongfus
	public static float timeSpent( Hero hero, float time ){
		return Nods.spend(hero, time);
	}

	//Hero.actUnlock: the alternate paths' gates say how they open
	public static boolean gateTapped( int cell ){
		return ZoneGates.tapped(cell);
	}

	//Hero.damage: dev menu
	public static boolean godMode( Char ch ){
		return DevMenu.godMode(ch);
	}

	//Hero.checkVisibleMobs: people and places met, for the route map
	public static void characterSeen( Mob mob ){
		RouteLog.saw(mob);
	}

	public static void landmarkSeen( Notes.Landmark place ){
		RouteLog.saw(place);
	}

	public static boolean landmarkUnnoted( Notes.Landmark place ){
		return RouteLog.unnoted(place);
	}

	//Hero.getCloser: path through allies, and lava if immune
	public static PathFinder.Path heroPath( Hero hero, int target, boolean[] passable, boolean[] fov ){
		return LavaWalk.heroPath(hero, target, passable, fov);
	}

	//Hero.getCloser: 0 if nobody is in the way, 1 if they swapped, -1 to look for another path
	public static int swapWithAlly( Hero hero, int step ){
		return AllySwap.swapStep(hero, step);
	}

	//Hero.earnExp: items that grow with the hero
	public static void heroLeveled( Hero hero ){
		ItemGrowth.heroLeveled(hero);
	}

	//Chasm.heroJump: nobody falls in the tutorial
	public static boolean noJump(){
		return Tutorial.noJump();
	}

	//Hero.die: nobody dies in the tutorial
	public static boolean savedFromDeath( Hero hero ){
		return Tutorial.saved(hero);
	}

	//Hero.search: broken magnifying glass
	public static float searchChance( float chance, boolean door ){
		return ForkTrinkets.findChance(chance, door);
	}

	//Hero.search: a search on purpose that found nothing
	public static void searchedNothing(){
		Tutorial.searchedNothing();
	}

	// *** Every character ***

	//Char.interact and Mob.cellIsPathable: lava is safe if fire can't hurt you
	public static boolean canCrossLava( Char ch, int cell ){
		return LavaWalk.open(ch, cell);
	}

	//Char.attack: grindstone
	public static int armorLeft( int dr ){
		return ForkTrinkets.armorLeft(dr);
	}

	//Char.attack, after attackProc: ally skill tree perks
	public static int attackLanded( Char att, Char enemy, int dmg ){
		return AllyTree.onHit(att, enemy, dmg);
	}

	//Char.attack, hit and miss: killer eye, stabbing sword
	public static void attacked( Char attacker ){
		ForkTrinkets.attacked(attacker);
	}

	public static void attackDodged( Char attacker, Char defender ){
		ForkTrinkets.dodged(attacker, defender);
	}

	//Char.attackProc: collars with a gem
	public static int charAttackProc( Char ch, Char enemy, int damage ){
		return AllyProgress.attackProc(ch, enemy, damage);
	}

	//Char.isImmune: glyphs against terrain, shared with allies
	public static boolean isImmune( Char ch, Class<?> effect ){
		return GlyphTerrain.immune(ch, effect);
	}

	// *** Creatures and allies ***

	//Hero: SPD's keys only work on the main path, ours open locks on the side paths and in the new regions too
	public static boolean keysStop(){
		return false;
	}

	//MobSpawner.getMobRotation: enemy variants and new regional enemies
	public static void mobRotation( ArrayList<Class<? extends Mob>> rotation, int depth ){
		ForkVariants.swap(rotation, depth);
	}

	//Mob.storeInBundle and restoreFromBundle: stronger regions
	public static void storeMob( Bundle bundle ){
		RegionStrength.store(bundle);
	}

	public static void restoreMob( Mob mob, Bundle bundle ){
		RegionStrength.restore(mob, bundle);
	}

	//Mob.act: hungry beasts go for the bait you threw; a cell, NO_BAIT or EATING_BAIT
	public static int baitStep( Mob mob ){
		return BeastBait.step(mob);
	}

	//Mob.surprisedBy: killer eye
	public static boolean surprise(){
		return ForkTrinkets.surprise();
	}

	//Mob.lootChance: pink gem
	public static float lootMulti(){
		return ForkTrinkets.lootMulti();
	}

	//Mob.info: what it's doing right now
	public static String mobStatus( Mob m ){
		return MobStatus.line(m);
	}

	//Mob.info: cunning, weaknesses
	public static String mobNotes( Mob mob ){
		return ForkMobInfo.notes(mob);
	}

	//DM200.canVent: not on its own side
	public static boolean holdsBack( Mob caster, int cell, int radius, Class<?> effect ){
		return FriendlyFire.holdsBack(caster, cell, radius, effect);
	}

	//Mob.act: ally orders and stances
	public static Char filterEnemy( Mob m, Char chosen, Collection<Char> recentlyAttackedBy ){
		return Seasons.filterEnemy(m, AllyOrders.filterEnemy(m, chosen, recentlyAttackedBy));
	}

	//Mob.Wandering: where an ally's orders take it, or ALLY_STAYS
	public static int wanderTarget( Mob m ){
		return AllyOrders.wanderTarget(m);
	}

	//DirectableAlly.Wandering: the same for roaming allies
	public static int roamTarget( Mob m, int fallback ){
		return AllyOrders.roamTarget(m, fallback);
	}

	//Mob.holdAllies: allies that come along to the next floor
	public static boolean followsHero( Mob m, int heroPos ){
		return AllyOrders.followsHero(m, heroPos);
	}

	//Mob.restoreAllies and Stasis: cells of the last floor mean nothing here
	public static void allyArrived( Mob m ){
		AllyOrders.arrived(m);
	}

	//Mob.restoreAllies: many allies can arrive together
	public static int freeCell( Level level, int from ){
		return Placement.nearestFree(level, from);
	}

	// *** Items ***

	//DriedRose: fusing the rose with the handle of abyss into the hollow rose
	public static final String ROSE_FUSE = HollowRose.AC_FUSE;

	public static boolean roseCanFuse( Hero hero ){
		return HollowRose.canOffer(hero);
	}

	public static void roseFuse( Hero hero ){
		HollowRose.askToFuse(hero);
	}

	//scrolls and potions that ask something: not lost if the game closes before the choice
	public static void holdChoice( Item item ){
		PendingUse.hold(item);
	}

	//Hero.spend and PotionOfMastery: whatever was being read or drunk is done
	public static void choiceMade(){
		PendingUse.used();
	}

	//the question when such a choice is cancelled
	public static String choiceWarning(){
		return PendingUse.warning();
	}

	//Item.doDrop: pets don't bring it back
	public static void itemLeft( int cell ){
		AllySenses.left(cell);
	}

	//Item.onThrow: bait for beasts
	public static void itemThrown( Item item, int cell ){
		Living.itemThrown(item, cell);
	}

	//Artifact.upgrade: tell the player
	public static void itemLeveled( Item item ){
		ItemGrowth.leveledUp(item);
	}

	//ClassArmor.upgrade: gems move to the class armor
	public static int gemsMoved( Item from, Item to ){
		return Sockets.transfer(from, to);
	}

	//Weapon.reachFactor: Book of Disintegration
	public static int reachBonus( Char owner ){
		return Books.LongReach.bonus(owner);
	}

	//Weapon.upgrade and Armor.upgrade: scribe
	public static boolean keepsRunes(){
		return ThirdSubs.keepsRunes();
	}

	//Armor.Glyph.genericProcChanceMultiplier: scribe
	public static float glyphMulti( Char ch ){
		return ThirdSubs.procMulti(ch);
	}

	//Armor.Glyph.desc: glyphs against terrain
	public static String glyphNote( Armor.Glyph glyph ){
		return GlyphTerrain.note(glyph);
	}

	//MeleeWeapon.onThrow: thrown melee weapons deal damage
	public static boolean meleeThrown( MeleeWeapon wep, Hero hero, int cell ){
		ThrownMelee.strike(wep, hero, cell);
		return Decay.brokeInFlight(hero, wep);
	}

	// *** Time Shifter: found weapons wear out, thrown ones carry him, blows take less time ***

	//EquipableItem.cast: true if there is no throw to do
	public static boolean leap( Hero hero, Item item, int cell ){
		return Leap.cast(hero, item, cell);
	}

	//Hero.onAttackComplete, once the blow is over
	public static float blowTime( Hero hero, float time ){
		return Hours.blowTime(hero, time);
	}

	//KindOfWeapon.timeToEquip
	public static float equipTime( Hero hero, float time ){
		return Hours.equipTime(hero, time);
	}

	//Invisibility.dispel: his blows don't start time again
	public static boolean keepsFreeze( Char ch ){
		return Hours.keepsFreeze(ch);
	}

	//MissileWeapon: durability, buttons and description
	public static float thrownUses( MissileWeapon wep, float uses ){
		return Decay.thrownUses(wep, uses);
	}

	public static void thrownWorn( MissileWeapon wep ){
		Decay.thrownWorn(wep);
	}

	public static void wearActions( Hero hero, Item item, ArrayList<String> actions ){
		Decay.actions(hero, item, actions);
	}

	public static void wearExecute( Hero hero, Item item, String action ){
		Decay.execute(hero, item, action);
	}

	public static String wearInfo( Item item ){
		return Decay.info(item) + Leap.info(item);
	}

	//SpiritBow and Wand: combat styles
	public static void arrowLanded( Hero hero, Char first, int cell, MissileWeapon arrow ){
		CombatStyle.arrowLanded(hero, first, cell, arrow);
	}

	public static int wandOverload( Wand wand, int lvl ){
		return CombatStyle.overloadLevels(wand, lvl);
	}

	public static void wandZapStarted( Hero hero, Wand wand, boolean spare ){
		CombatStyle.startZap(hero, wand, spare);
	}

	public static int wandZapEnded( Hero hero, Wand wand ){
		return CombatStyle.endZap(hero, wand);
	}

	public static int wandPlainLevel( Wand wand ){
		return CombatStyle.plainLevel(wand);
	}

	//DamageWand.damageRoll: a hat with ears
	public static int wandDamage( int dmg ){
		return Nods.wandDamage(dmg);
	}

	//Ring.getBonus: gem necklace
	public static int ringBonus( Char target, Class<?> type ){
		return ForkTrinkets.ringBonus(target, type);
	}

	//ElementalBlast: restored wands
	public static void registerElementalBlast( HashMap<Class<? extends Wand>, Integer> effectTypes,
	                                           HashMap<Class<? extends Wand>, Float> damageFactors ){
		ForkWands.registerElementalBlast(effectTypes, damageFactors);
	}

	public static void elementalBlastOnChar( Class<? extends Wand> wandCls, Char ch, float effectMulti ){
		ForkWands.elementalBlastOnChar(wandCls, ch, effectMulti);
	}

	//Bomb.EnhanceBomb: bombs from other mods
	public static void registerBombs( Map<Class<? extends Item>, Class<? extends Bomb>> recipes ){
		ForkLoot.registerBombs(recipes);
	}

	public static void registerBombCosts( Map<Class<? extends Bomb>, Integer> costs ){
		ForkLoot.registerBombCosts(costs);
	}

	//Generator: the fork's items at the end of its tables, and their switches
	public static void registerLoot(){
		ForkLoot.registerItems();
	}

	public static void applyLootSettings(){
		ForkLoot.applySettings();
	}

	//Generator.restoreFromBundle: artifacts added since that save
	public static boolean olderArtifacts( float[] saved, float[] now ){
		return ForkLoot.olderArtifacts(saved, now);
	}

	//Bomb.explode: cracked walls
	public static void explosion( int cell ){
		ZoneGates.explosion(cell);
	}

	//PotionOfLiquidFlame: weaker near water, fizzles on it
	public static int liquidFlameAmount( int cell, int normal ){
		return WaterPotions.liquidFlameAmount(cell, normal);
	}

	//PotionOfStormClouds: storms electrify water
	public static void stormShatter( int cell ){
		WaterPotions.stormShatter(cell);
	}

	//Recipe: the fork's own recipes, and what can be melted for them
	public static void findRecipes( ArrayList<Item> ingredients, ArrayList<Recipe> result ){
		ForkRecipes.find(ingredients, result);
	}

	public static boolean usableInRecipe( Item item ){
		return ForkRecipes.usable(item);
	}

	//AlchemyScene: fine recipe
	public static int savedEnergy( int cost ){
		return ForkTrinkets.savedEnergy(cost);
	}

	//MasterThievesArmband: something was stolen from a shop
	public static void shopRobbed(){
		Seasons.shopRobbed();
	}

	//Holiday.getCurrentHoliday: the player can keep a holiday on, or have none
	public static Holiday holiday( Holiday byDate ){
		return Season.holiday(byDate);
	}

	//WndTradeItem: lucky glove
	public static int sellPrice( int price ){
		return ForkTrinkets.price(price);
	}

	// *** Journal ***

	//Badges: the places a badge asks for, null if it asks for none
	public static String[] badgeParts( Badge badge ){
		return ForkBadges.parts(badge);
	}

	public static String badgePartName( Badge badge, int i ){
		return ForkBadges.partName(badge, i);
	}

	//Badges.announce: its star shines in the sky of badges
	public static void badgeEarned( Badges.Badge badge ){
		BadgeSky.earned(badge);
	}

	//Catalog
	public static Class<?>[] helmetsAndShields(){
		return Gear.all();
	}

	public static Class<?>[] modBombs(){
		return ForkLoot.modBombs();
	}

	//Bestiary: the fork's creatures
	public static Class<?>[] regionalCreatures(){
		return ForkBestiary.regional();
	}

	public static Class<?>[] rareCreatures(){
		return ForkBestiary.rare();
	}

	public static Class<?>[] questCreatures(){
		return ForkBestiary.quest();
	}

	public static Class<?>[] bossCreatures(){
		return ForkBestiary.bosses();
	}

	public static Class<?>[] neutralCreatures(){
		return ForkBestiary.neutral();
	}

	//WndJournal: what is known of a creature after so many kills
	public static String bestiaryKnowledge( Mob mob, int kills ){
		return ForkBestiary.knowledge(mob, kills);
	}

	//HeroClass.spritesheet and splashArt: the look the player chose for this hero, or null for its own
	public static String skinSheet( HeroClass cls ){
		return Skins.sheet(cls);
	}

	public static String skinSplash( HeroClass cls ){
		return Skins.splash(cls);
	}
}
