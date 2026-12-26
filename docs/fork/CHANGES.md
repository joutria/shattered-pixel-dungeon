# Crossroads Pixel Dungeon: changes from Shattered Pixel Dungeon

Base: SPD v4.0.4

## Infrastructure
- GitHub Actions workflow that builds the release APK on every push (`.github/workflows/build-apk.yml`).
- PC test build (`.github/workflows/build-desktop.yml`): self-contained Windows and Linux apps on every push.
  `-Pindev` in `desktop/build.gradle` makes an INDEV desktop build (title
  "Crossroads Pixel Dungeon INDEV"; saves stay in the old "Shattered Pixel Dungeon INDEV" folder; no update checks).
- Automatic checks of floors and texts (`.github/workflows/checks.yml`, `tools/checks`, see [CHECKS.md](CHECKS.md)).
  Its only hook in the game is `Random.fixed`, never set while playing.
- `tools/sync-upstream.sh` and `docs/fork/UPDATING.md` for merging new SPD releases.
  `tools/fork/resolve_merge.py` settles the harmless conflicts of a merge and reports what it did.

## Name, logo and main menu
- The game is "Crossroads Pixel Dungeon" (`appName` in `build.gradle`). What must **not** change: the Android
  package (`com.shatteredpixel.shatteredpixeldungeon.indev`), the signing key and the desktop save folder
  (`DesktopLauncher.saveTitle`), or players lose their saves and updates. The game finds its repository by
  GitHub id (`ForkUpdates`, `ForkNews`), so renaming the repository is safe.
- `Messages.getFromBundle` puts the game's name in place of SPD's (also as Chinese and Korean write it), except in keys that
  start with `fork.` and the two that really are about SPD. SPD's changelogs and credits are untouched.
- Title: `custom/title_crossroads.png` (hook in `BannerSprites`), built from SPD's own title letters. Icons:
  two crossing stairs in the colours of SPD's chest, `custom/icon_crossroads.png` in the menus.
- Main menu: "New content" (`fork/ForkMenuButton`) replaces the Patreon button, News lists the fork's GitHub
  Releases (`services/news/forkNews`), Changes opens on our versions ([PATCH_NOTES.md](PATCH_NOTES.md),
  `fork/ForkChanges`), About starts with this game and keeps every original credit. The Patreon prompts after
  the first boss and after winning are off. Crash reports are no longer addressed to SPD's developer.

## Gameplay
Every feature can be switched off with the "New content" button of the main menu
(`fork/ForkSettings.java`). Fork code lives in `core/.../shatteredpixeldungeon/fork/`; SPD files only get
one-line hooks marked `//fork:`, which call `fork/ForkHooks` or, from scenes and windows, `fork/ForkUi`. Where a line
below says that a system has a hook in an SPD file, that hook goes through one of those two classes.

- **Enemies avoid hazards**: clever enemies (casters, thieves, golems, DMs, elementals, bosses, champions,
  allies) and ~20% "cunning" regular enemies won't path through harmful fire, gas, frost or electricity.
- **Smart fleeing**: those enemies run for water when burning and step out of harmful gas.
- **Restored wands**: Blink, Flock, Teleportation and Avalanche (removed in SPD 0.3.0).
- **Restored artifacts**: Lloyd's Beacon (same floor only, blocked in boss arenas) and Cape of Thorns.
- **Element combos**: toxic gas explodes in fire, oil slicks burn, fire by water makes steam,
  frozen water becomes slippery ice, explosive barrels on floors 2+.
- **Element weaknesses**: some enemies take +50% from fire, frost or shock; anything in water takes +50% shock.

- **Darkest Pixel Dungeon artifacts** in the loot pool (Cloak of Sheep, Cracked Coin, Eyes of the Elder,
  Gold-plated Statue, Hand of the Elder, Handle of the Abyss, Heart of Satan, Riemann's Manifold Shield,
  Hand of Midas; carrying the dried rose and the handle of abyss lets you fuse them into the hollow rose,
  `fork/items/artifacts/darkest/HollowRose.java`; the surface ending tells whether the rose was carried out, left
  behind or fused, `RoseEnding.java`), plus the Potion of Might, Scroll of Magical Infusion, Stunning and Blinding enchantments,
  Well of Transmutation, pressure (meter under the health bar, `fork/hero/PressureBar.java`), day/night, Wand Guard, Glow Worm, YAPD floor feelings, water-aware
  potions, stealth by light plus the Lantern, enemies that use terrain, and relics to bless gear (max 3).
  Artifacts that can't level (`levelCap` 0, the right Eye of the Elder) stay at +0 whatever gives them levels
  (`DarkestArtifact.level/upgrade/degrade`; old saves load at +0), and `Artifact.visiblyUpgraded` shows no level for them.
  With the Eye of Newt carried, whatever an Elder's eye hits stays sensed for 4 turns per tile of the trinket's mind
  vision (`ElderEyes.newtMark`, Talisman of Foresight's awareness buff).
- **Items that join** (v2.3, the story of each link in [LORE.md](LORE.md)): the four Midas items link when two
  are carried (`MidasSet`: gold flows between them, food picked up turns to gold, hook in `Hero.actPickUp`); the hand
  and the eyes of the Elder work as one (`ElderEyes.whole`); Ilsa's compass (`fork/items/relics/IlsaCompass`, sold once
  by the Relic trader) points to pages and hidden doors and costs Pressure for finished maps; Sister Ash can lay a
  relic's owner to rest instead of blessing (+1 max health, up to 25 a run).
  v2.3.1: the cloak of sheep used while invisible with the cloak of shadows worn sends the hunters to the sheep
  (`CloakOfSheep.Ambush`, +50% on the next blow; beasts come for the hero); the cup of suffering can be poured into a
  worn chalice of blood to pay its upgrade, binding it (`CupOfSuffering.staysOn`, hook in `EquipableItem.doUnequip`);
  the freed prisoner leaves a broken shackle that forges into the ethereal chains (free pulls and rescue for friends, no
  self-pull; hooks in `EtherealChains`); a full timekeeper's hourglass can bring dawn or dusk (`DayNight.turnSky`, the
  shift is kept in ForkQuests; hook in the hourglass's options window).
  v2.3.2: spellbooks can be fed to a worn unstable spellbook, which then sometimes casts their spells instead of a scroll
  (`fork/items/books/BorrowedSpells`, hook in `UnstableSpellbook.doReadEffect`); every dwarf keep has a frozen vault
  that only the suspicious key opens (`fork/quests/DwarfVault`: an exile ally for three floors, or the chest now); the
  crystal ball with the talisman of foresight shows what waits by the stairs down, for Pressure and an earlier voice
  (`ForkTrinkets.glimpse`, `AmuletVoice.nearer`).
- **Quests and NPCs** (`fork/quests/`): Sister Ash (blessings paid with relics, free one per quest),
  the Hunter (bounties on marked champions), a chained Prisoner who becomes an ally, a Lost Adventurer to
  escort, a Wandering Alchemist, the Echo of your last fallen hero, and the Chronicler. Quests are listed in
  the journal's notes tab. Each NPC has its own switch.
- **Who the NPCs are** (v2.0): people of the surface who followed the Amulet's dream down and stopped. Texts that change with each
  visit are numbered keys (`sisterash.hello_1..3`, `hunter.hello_2..5`, `reward_1..5`), so a new visit needs its own text. The Bard sings
  about the NPCs already helped (`Bard.verse`), a hired rival tells the dream of their class (`dream_<class>`), and the first walk into
  each new region shows `intro_<region>` (`ForkRegions.intro`, called from `InterlevelScene`). Store keys: `hunter_met`, `rival_dream`.
- **The Amulet's voice** (`fork/story/AmuletVoice.java`, v2.0): four lines per class on the way down (floors 21, 31, 41 and 46 as shown, or
  SPD's 11, 16, 21 and 24 without the new regions), its offer in `AmuletScene`, and the two endings. `SurfaceScene` names everyone helped
  in the run (`helped()`): a new quest NPC needs a line there and a `back_<id>` text. A new class needs `voice1..4_`, `offer_`, `use_`
  and `home_<class>`. Store key: `amulet_voice`.
- **Quest kinds and rumors** (v2.0): besides `QuestMark.markTarget` there is `QuestMark.markGroup` (all of them have to die; Sister Ash's
  second shrine) and `QuestPiece.scatter` (three things to find on the floor; the Ward, the Veil, and the Hunter's 2nd and 4th bounties,
  whose beast appears at the last one). `QuestLog.target` words the journal's step. `fork/story/Rumors.java` adds one line to a greeting:
  the last boss beaten, or a friend of the speaker you helped. Store keys: `<quest>_left`, `<quest>_group`, `rumor_*`.
- **Pieces always within reach** (v2.1.3): `QuestPiece.pieceCell` picks among every cell walkable from the stairs
  (`Placement.reachable`), away from the giver if it can, never behind a locked or hidden door. The Veil's shards of light
  glow and are revealed on the map. Talking to the Ward's or the Veil's giver while the errand is open calls
  `QuestPiece.recover`, which moves pieces lying out of reach and brings back missing ones. `QuestNPC.freeCell` (quest
  givers, marked targets, mission items, echo portals, rivals...) and `ForkFloor.dropSomewhere` fall back to a cell the hero
  can walk to, never to any free cell; `dropSomewhere` says when it found no room, so the heirloom waits for the next run.
  The Soul Eater only eats plain loot: no keys, unique or quest items.
- **The surveyor's log** (`fork/lore/`, v2.5, switch `EXPEDITION_PAGES`): 15 pages of the old expedition, three per new region,
  dropped like SPD's lore pages from `RegionLevel.createItems` (one per region and run, the first missing one, on floor
  1 + pages of that region already found; its own seeded generator, so the floor stays the same).
  `Expedition.levelSwitched` places it on floors made before v2.5, in runs in progress. Ilsa's compass points to these pages too. Found pages are kept across runs
  in the preferences (`fork_lore_expedition`), listed in the journal's Story tab, read by the Cartographer (free floor map each, also if you carry Ilsa's compass)
  and mentioned once per run by five speakers in `Rumors` and by the Bard. Story canon and key rules: [LORE.md](LORE.md).
  Store keys: `lore_<region>`, `lore_got_<page>`, `lore_read_<page>`, `lore_run`, `rumor_log_*`.
- **Bestiary knowledge** (`fork/ForkBestiary.java`): stats at 5 kills, weaknesses and immunities at 15,
  relic drop chance at 30.
- **Oaths** (`fork/oaths/`): an altar at the start of each region offers 3 oaths; keep one until the
  region boss dies to pick a perk (max 5 per run).
- **Volcanic Rifts** (`fork/zones/`): an optional 2-floor side area from a crack on floor 11-13, with lava,
  fire vents, Salamanders, Ash Bats and the Magma Colossus mini boss. Uses branch 2.
- **Echoes of the past** (`fork/echoes/`): the Chronicler opens portals to one-room arenas with
  remakes of the old Goo, Tengu, DM-300, Dwarf King and Yog-Dzewa (branch 3). Each drops an echo shard;
  five shards call a final reward. The ways in are golden mirrors with the boss inside (`EchoMirrors.java`,
  drawn from the floor's transitions, so saves need nothing). Travel in and out of branches 2 and 3 goes through `fork/ForkWorld.java`
  (hooks in `levels/Level.java`, `levels/CavesLevel.java` and `levels/CityLevel.java`).
- **Enemy variants** (`fork/mobs/variants/`): about 1 in 6 gnolls, skeletons, brutes and monks is a variant
  with a ranged shot every few turns (`Volley.java`): gnoll slinger (stone, 3 turns), skeleton archer (arrow,
  4 turns), bolas brute (half damage + 3-turn cripple, 6 turns) and shuriken monk (60% damage, 4 turns).
  Slingers and archers wait in place while they reload. Hook: `actors/mobs/MobSpawner.java`.
- **New normal-path enemies** (`fork/mobs/`, switch "New enemies", hook in `fork/mobs/RegionalMobs.java`
  called from the variants hook): mud slug and leech (sewers), mad alchemist and guard dog (prison), miner mole
  (caves, beside the salamander), gargoyle and court mage (city), shade and soul eater (halls). Each replaces a
  random spawn about 35% of the time. Shared helpers: `Caster.java` (ranged spell with cooldown) and
  `ForkMobSprite.java`.
- **Four more optional zones** (`fork/zones/ForkZones.java`, one 2-floor branch per region, each with a switch):
  Flooded Cisterns (sewers, branch 4: up to 3 small patches of current that slow anyone wading through
  them, marked with pale teal swirls; electric eels, Eel Mother), Quarantine Ward (prison, branch 5:
  gas vents, infected patients, Plague Doctor), Cold Vaults (city, branch 6: slippery ice, frost wraiths,
  Frost Guardian) and the Veil (halls, branch 7: darkness, braziers, veil stalkers, Shadow Lord). The Volcanic
  Rifts now use the same framework. The zone opens from one floor of its region; leaving the second floor
  returns to the main path one floor down. Like SPD's own branches, zone floors have no locked or crystal
  chests and no keys (keys only remember the depth, so a zone chest's key pointed at the main-path floor);
  `ZoneHelper.removeKeys` turns those chests into normal ones.
- **More NPCs** (`fork/quests/`, each with a switch): the Gambler (off by default: dice and mystery bags),
  the Cartographer (floor maps, Magic Mapping, zone rumours), the Tamer (gives a pet, rod and fish), the Bard
  (up to 3 temporary boosts) and the Relic Trader (relics for gold, gems, +1 wand/ring or an artifact).
- **Ideas from FATE** (`fork/fate/`, group "FATE ideas"): a pet that fights with you and transforms when
  fed rare fish (crab, bat, salamander, spider; golden fish makes it permanent), fishing with a rod in any
  water, socketable gems (one per weapon/armor: on-hit effect or damage resistance; hooks in
  `items/weapon/melee/MeleeWeapon.java` and `items/armor/Armor.java` info) and heirlooms (your last dead
  hero's best item waits on floor 1, capped at +1; hook in `actors/hero/Hero.java`).
- **Unique items** (`fork/fate/Uniques.java`, switch in "FATE ideas"): 8 weapons and 4 armors with their own
  name, fixed level (+2/+3) and enchantment or glyph, and a special power (lifesteal, execute, berserk, slayer,
  reflect, bulwark, dampen). Each appears at most once per run: 30% from bosses and mini bosses, 0.3% from other
  enemies, picked near the depth's tier. Sprites are recolours of their base item (row 5 of `items_custom.png`).
- **Borrowed classes** (`fork/classes/`, switch "Borrowed classes" in group "Classes"): four playable classes
  from other forks, rewritten for SPD's talent system. Sorceress (Darkest PD): extraction flask that distills
  one seed into its potion, staff that poisons, salt, resists poison and caustic gases; subclasses Astrologer
  (random blessing when distilling) and Witch (exotic potions, faster flask). Exile (Darkest PD): gourd that
  heals and makes him drunk (+20% melee damage, worse aim), short spear with reach 2, +15% damage with reach
  weapons, flycutters, +15% magic damage taken; subclasses Lancer (pierces to the enemy behind) and Drunkard.
  Necromancer (Remixed PD): grimoire that raises skeleton allies (they decay, kills recharge it); subclasses
  Lich (life drain, poison immunity) and Bone Lord (two skeletons). Elf (Remixed PD): elven bow (a spirit bow),
  elven dagger, walks through grass like the Huntress; subclasses Scout (shot after moving) and Shaman
  (lightning arrows). Every talent of these classes and their subclasses is their own (11 per class, 3 per
  subclass), none borrowed from SPD's heroes; effects live in `ForkClasses.java`, `BoneMinion.java` and
  `ExtractionFlask.java`, with extra hooks in `Talent.onPotionUsed`, `HighGrass` (seed chance), the rest and
  stealth hooks of `ForkHooks`, and `ClassTrait` (per-turn effects). Hooks: `actors/hero/HeroClass.java`,
  `HeroSubClass.java`, `Talent.java`, `Hero.java` (accuracy, evasion, speed, grass), `scenes/HeroSelectScene.java`
  (hidden when off, two rows of hero buttons), `items/armor/ClassArmor.java`, `windows/WndHeroInfo.java`,
  `ui/Icons.java`, `Badges.java` (no mastery badge), the Blacksmith, Wandmaker and Vault Mirror, and
  `levels/features/HighGrass.java`. Smoke-tested in the desktop build: every class starts, uses its item,
  fights with all talents maxed, upgrades its armor and survives save and reload.
- **Armor abilities of the borrowed classes** (`fork/classes/abilities/`): each borrowed class has three
  abilities of its own, and its subclass turns each one into a different form (shown in the ability text).
  Sorceress: Starfall (Astrologer: one star on each of the 3 nearest enemies; Witch: corrosive gas),
  Malediction (Astrologer: sealed fate, half the lost health again when it ends; Witch: the curse jumps on
  death), Arcane Ward (Astrologer: sees every creature; Witch: random healing, haste or invisibility). Exile:
  Lance Charge (Lancer: +50% damage and pins; Drunkard: dizzy and berserk enemies), Exile's Cry (Lancer: also
  vulnerable; Drunkard: enemies fight each other), Last Drink (Lancer: next 3 attacks always hit for +50%;
  Drunkard: double heal and half damage taken). Necromancer: Raise the Horde (Lich: one more, spectral
  skeletons burst; Bone Lord: one bone colossus), Soul Drain (Lich: overheal becomes a shield; Bone Lord: heals
  and enrages skeletons), Death Touch (Lich: kills up to 35% health and refunds charge; Bone Lord: the risen
  skeleton never crumbles). Elf: Arrow Storm (Scout: 5x5, harder, marks targets; Shaman: roots and grass),
  Call of the Forest (Scout: invisible and fast; Shaman: healing grove), Wind Step (Scout: longer, invisible
  and fast; Shaman: blows enemies away). 36 new tier 4 talents (3 per ability). Hooks: `HeroClass.armorAbilities`,
  `Talent.java`, and `ForkClasses` (accuracy, attack, incoming damage, mob death); the Bone Minion gained the
  spectral, colossus and eternal variants. Ability icons are Remixed PD's original spell icons
  (`hero_icons_custom.png`, indices 8-19). Smoke-tested in the desktop build: all 12 abilities in their plain
  and both subclass forms, plus save and reload.
- **Bigger backpack** (switch "Bigger backpack" in group "Items", on by default): one more row, 25 slots
  instead of 20. Hooks: `Belongings.Backpack.capacity`, `windows/WndBag.java` (6 rows),
  `ui/InventoryPane.java` (desktop pane grows by one row while the backpack is shown).
- **Remains and other class systems for the borrowed classes**: a fallen hero of a borrowed class now leaves
  its own remains in the next run instead of the Warrior's seal shards (`fork/classes/`, hook in
  `items/remains/RemainsItem.get`): cracked flask (Sorceress, purges harmful effects), cracked gourd (Exile,
  bless), grimoire page (Necromancer, raises a skeleton) and elven bow shard (Elf, senses nearby creatures).
  The victory screen shows the borrowed classes' own avatars (`custom/avatars_fork.png`, hook in
  `scenes/SurfaceScene.java`), and the Scroll of Metamorphosis only offers their talents while the switch is
  on and never offers talents that need another class's item (hook in `ScrollOfMetamorphosis.java`).

## Art
- Darkest Pixel Dungeon artifacts, the Wand Guard, Glow Worm, Abyss Warrior and the quest NPCs (Sister Ash,
  the Chronicler, the Wandering Alchemist, the Lost Adventurer, the Prisoner and the oath altar) use
  Darkest Pixel Dungeon's original sprites (github.com/egoal/darkest-pixel-dungeon, GPL-3.0), in
  `assets/custom/dpd_*.png` and rows 2-3 of `items_custom.png`. The same applies to the mud slug, mad
  alchemist, soul eater, Plague Doctor, Shadow Lord, the pet rat and the Gambler, Cartographer, Tamer, Bard and
  Relic Trader. Gems are Darkest PD's seed gems and the rod its hook (row 4 of `items_custom.png`); fish are
  recolours of SPD's piranha.
- The remains of the borrowed classes are cracked versions of their own items (flask, gourd) and recolours of
  SPD's torn page and bow fragment; their victory avatars are Darkest PD's and Remixed PD's original avatars.
- The borrowed classes use their forks' original art: Sorceress and Exile hero sheets and their items
  (staff, salt, extraction flask, short spear, flycutter, gourd, class armors) from Darkest Pixel Dungeon;
  Necromancer and Elf from Remixed Pixel Dungeon (github.com/NYRDS/remixed-dungeon, GPL-3.0), whose layered
  body, head and armor sprites are composited into SPD's 12x15 hero sheet format
  (`assets/custom/rmx_*.png`), plus its elven bow, elven dagger, spell book and class armors (row 6 of
  `items_custom.png`). Subclass icons (`hero_icons_custom.png`) are coloured silhouettes of those items, and
  the hero select backgrounds (`splashes/fork_*.png`, v2.7.12) are original pixel art, a place from each hero's
  story with their victory portrait in it, generated by `tools/art/hero-places`. New talents reuse SPD talent icons.
- The echoes of DM-300 and Yog-Dzewa's fists use SPD v0.7.5's original sprites (`assets/custom/old_*.png`);
  the other old bosses never changed sprite.
- Potion of Might and Scroll of Magical Infusion reuse SPD's Elixir of Might and exotic scroll sprites;
  relics and echo shards are recolours of SPD's dwarf token and shard; Salamander, Ash Bat and Magma Colossus
  are recolours of SPD's snake, bat and golem; leech, infected patient, gargoyle and veil stalker are recolours of
  Darkest PD's larva, undead, statue and skull; guard dog, miner mole, court mage, shade, frost wraith, Frost
  Guardian, electric eel and Eel Mother are recolours of SPD's rat, warlock, wraith, golem and piranha; and the enemy variants are recolours of their base enemy
  (`assets/custom/fork_*.png`). Sprite style notes for new art: `docs/fork/SPRITES.md`. The Lantern is the only sprite drawn
  for the fork.

## New regions on the way down (`fork/regions/`)
- Five new 5-floor regions, one after each SPD boss and one after Yog, so the descent is 51 floors
  (Amulet on 51): Spider Nest, Earthen Deep, Frozen Ruins, Necropolis, Bowels of Yog. Region k lives on
  branch 10+k at depths 5k+1..5k+5, so it scales like the SPD region after it and all SPD content (quests,
  mine, vault, the fork's zones and echoes) keeps its depths. `ForkRegions.remap` rewires the default
  stairs in `LevelTransition`; `displayDepth()` is the floor number shown (menu, log, journal, rankings).
- `RegionLevel` uses the painter of the SPD region after it, a tile sheet recoloured from that region's
  (`assets/custom/tiles_region_*.png`, made by gradient-mapping SPD's sheet), Remixed Dungeon water, and
  that region's music. The boss floor (`RegionBossLevel`) is not sealed; the boss guards the stairs.
- 27 enemies and 5 bosses in `fork/regions/mobs/`, sprites copied from Remixed Dungeon
  (github.com/NYRDS/remixed-dungeon, GPL-3.0) into `assets/custom/regions/`.
- Guaranteed drops count each region (old or new) as its own floor set (`ForkRegions.dropDepth`).
- Runs started before this change keep SPD's 26 floors (run key `regions_on`).
- Hero level cap raised from 30 to 99. `ForkOverlevel` (setting `overlevel_mobs`) makes enemies whose
  maxLvl you passed by more than 2 tougher, +5% per level up to +60%, through
  `AscensionChallenge.statModifier`.
- `RegionDecor`: inner-corner cobwebs (real `Web` blobs, 100000 turns, never next to doors or in corridors)
  in the Spider Nest, and harmless particle-only blobs (dust, snow, grave mist, blood) elsewhere.
- 12 more enemies from Remixed sprites; `Region.mids` are mid-tier enemies, about 1 in 12 spawns
  (`RegionLevel.MID_EVERY`). Spider enemies are immune to webs.
- Shops: `Dungeon.shopOnLevel` is true on each region's first floor; `RegionShop.themedStock` adds region
  items, the region after Yog stocks like SPD's last shop, and sand bags only come from SPD's shops.
- `ShopRescue` + `CapturedShopkeeper`: one region per run (run key `region_rescue`) has its shopkeeper and
  stock taken away at generation and a guarded captive on the floor; freeing them restores the shop and
  `Shopkeeper.sellPrice` gives 20% off in that region.
- `fork/quests/PetShopRoom` + `PetDisplay`: the Tamer's floor gets her own room with one display animal per
  species; talking to one buys it through `Tamer.buyPet`.

## Testing tools
- **Dev menu** (`fork/dev/`): a "Dev menu" button in the in-game menu. Spawn any item (read from SPD's own
  loot tables, so new SPD items appear automatically) or enemy (optionally forced cunning), place gases,
  elements, water, grass and explosive barrels, kill all enemies, god mode, heal, levels, strength, gold,
  upgrade/identify items, reveal the map, teleport and jump to any floor. Items and enemies show what they
  are before you take or place them, actions that change the game ask first, and on desktop every button,
  item and enemy has a tooltip. On by default in debug builds and
  for whoever played on Android before v1.10.8 (`ForkSettings.keepTester`), off for new installs; the "Dev menu" checkbox in the title-screen fork window overrides that.
  Hooks: `windows/WndGame.java` (button) and `actors/hero/Hero.java` (god mode). Spanish texts in
  `messages/custom/custom_es.properties`.

## APK self-updater
- Every push to master publishes a GitHub Release `build-N` (N = Actions run number) with
  `crossroads-pixel-dungeon.apk` (and a copy under its old name, `shattered-pixel-dungeon-fork.apk`; `.github/workflows/build-apk.yml`, and
  `tools/release/publish.sh`, tested by `tools/release/test.sh`). It becomes the latest release only if its version in the
  patch notes is higher than every published one; otherwise it is a pre-release, which phones never download. So a change
  players should get needs a new version, and undoing a version needs a new number too. If the build of a version fails, the next
  build that works publishes it. Keeps the 10 newest versions and the 3 newest pre-releases. Latest APK:
  `https://github.com/joutria/crossroads-pixel-dungeon/releases/latest/download/crossroads-pixel-dungeon.apk`.
- APKs use `services/updates/forkUpdates` instead of SPD's updaters: from the title screen and
  on entering a floor (once an hour, Wi-Fi only unless changed in Settings > Data) it reads the latest
  release; if its build is newer than `BuildConfig.FORK_BUILD`, the APK starts downloading in the background
  with DownloadManager (`android/src/github/.../ForkUpdateHook.java`). `fork/update/ForkUpdateBar` draws a
  1px line along the top of every screen that fills as it downloads (hooks in `PixelScene.update/draw`) and
  turns green when done; the game log says so. The player installs when they want: "Install update" in the
  in-game menu (saves first) or the "Update" button on the title screen. A finished download survives
  restarts (id kept in SharedPreferences). Android asks once to allow installing apps from the game.
- The published APK is the release build (R8 only shrinks the libraries, `android/proguard-rules.pro`), with the
  `.indev` package of the old debug builds so it installs over them and keeps saves. Signing: [SIGNING.md](SIGNING.md).
  Version name shows the build: `4.0.4-b57`.
- The Google Play version (`-Pplay`) has no self-updater code at all: it builds with SPD's empty `debugUpdates` and the
  stub `android/src/play/.../ForkUpdateHook.java`, and `build-apk.yml` fails if `ForkUpdates` ends up in its `.aab`.
- Local backup (Settings, Data, Backup & Restore): `fork/backup/ForkBackup` adds the fork's files kept between runs and
  the settings to SPD's `backup.dat` (hooks in `WndAndroidLocalBackupRestore`, `GameSettings.all`), so players move their
  progress from the GitHub APK to the Google Play version. Skips the tester flag, the dev menu and the run log consent.

## Allies: orders, skills, levels, gear, captives (group "Allies" in the fork settings)
- `fork/allies/AllyOrders`: orders (follow, hold, go there / attack, roam and hunt, retreat) and stances
  (aggressive = SPD, defensive, passive) for any ally, stored in the hidden `OrderBuff`. An ally never given
  an order behaves as in SPD. Opened by examining an ally (`GameScene.examineObject`) or with the
  `CommandWhistle` (since v2.2.1 the Orders ability, learnt with the first ally of a run; see Learned abilities). Hooks: `Mob.act` and
  `Mob.Hunting.handleUnreachableTarget` (filterEnemy), `Mob.Wandering.continueWandering` (wanderTarget),
  `Mob.holdAllies` (followers change floors), `DirectableAlly` commands (directed / roamTarget).
  Switch ALLY_ORDERS; ALLY_CARE (allies heal while you rest, `Hero.rest` via ForkHooks).
- `AllySkills`: per-ally skills window with cooldowns (taunt, charge, second wind; pet skill per shape;
  bone burst for necromancer skeletons).
- `AllyProgress`: ally XP and levels 1-10 (`AllyData` buff), self-healing from lv 3, item pack from lv 5,
  gear slots (collar, barding, bond charm) that only drop (3%, max 1 per floor) while you have an ally.
  Hooks: `Char.attack` (damageMulti), `Char.damage` (incomingDamage), ForkHooks.mobDied. Switch ALLY_PROGRESS.
- `AllySwap`: the hero's path may go through allies, swapping places on the way (`Hero.getCloser`). ALLY_SWAP.
- `Captive`: Brogue-style shackled monster with a sleeping jailer on ~20% of main-path floors from 3 (`ForkFloor`);
  tapping it (`Char.interact`) offers to free it. Switch CAPTIVES.
- Tamer pet shop: crab, bat, snake (new pet shape), spider, salamander; up to two pets. Pets remember their
  own species (`Pet.baseForm`) when a fish's change wears off.
- `fork/MobStatus`: status line at the top of every creature's description (`Mob.info`).
- `fork/hero/HeroDetails`: 4th tab in the hero window (`WndHero`) with combat numbers, equipment sets, resistances,
  masteries and factions. `fork/hero/HeroOverview` fills the first tab. Both extend `StatList`: a new stat is one
  `cell(...)` or `line(...)` with its icon, value and explanation (shown on tap). The lightning icon is ours, first
  slot of `large_buffs_custom.png`. The window is taller in portrait when there is room.
- Sprites: whistle, collar, barding, charm in `custom/items_custom.png` row 6, cols 1-4 (drawn for the fork).

## Gem sockets, reworked (asked by Jose 2026-12-21)
- `fork/fate/Sockets`: sockets per item by tier (1-2: 1, 3-4: 2, 5: 3; uniques +1; thrown weapons none), up to
  one extra opened by the blacksmith. Gems have grades (rough/polished/flawless, `Gem.grade`); effects scale with
  the sum of grades of a kind, and 2+ gems of one kind in an item resonate (stronger effect). Old single-gem saves
  load as one rough gem (`fork_gem` key).
- `Gem`: confirmation window before socketing (sockets used/total, the effect with this gem, the enchantment is
  kept, which gem breaks if replacing); FUSE action (3 of a kind and grade -> next grade); TAKE OUT GEM action on
  weapons/armor (gem drops a grade, rough breaks; hooks in `MeleeWeapon`/`Armor` actions and execute).
- `SocketMarks`: per-socket squares at the bottom left of item slots (`ItemSlot`).
- `SmithSockets`: troll blacksmith options "open a socket" (500 + 500 per use, favor) and "take gems out intact"
  (250). Reforge moves the destroyed item's gems and extra socket to the kept item (`WndBlacksmith`).
- Scroll/Water of Transmutation: gems follow the weapon (`ScrollOfTransmutation.changeItem`), and gems themselves
  can be transmuted into another kind of the same grade. Class armor keeps the armor's gems (`ClassArmor.upgrade`).

## Pets that flee, choosing who gets what, companion tabs (asked by Jose 2026-12-22)
- `fork/allies/PetFlight`: a pet at ally level 5+ runs away instead of dying (`Pet.die`), and finds you on the next
  floor you reach at half health, with its level, gear and pack. Saved in the game file (`ForkQuests` store/restore),
  so it works in games in progress; a fled pet still counts toward the 2-pet limit.
- `Fish`: with two pets on the floor, tap the one that gets the fish.
- Ally gear (`AllyProgress.AllyGear`): "Put on ally" button; with several allies, tap the one that gets it.
- `fork/allies/WndAllyInventory`: inventory tabs, one per ally on the floor (up to 3, nearest first), showing gear and
  pack; one-line hook in `WndBag` (only when browsing, not when picking an item).
  The hero's bag is in the same window: a tap passes an item to the other side. What may move is decided by
  `AllyProgress.canGive/give/takeBack/takeOff`; slots shrink until both sides fit the screen.

## Ally skill trees (asked by Jose 2026-12-22)
- `fork/allies/AllyTree`: three branches for every ally (Ferocity, Guard, Instinct) plus a species branch first
  (each pet shape, necromancer skeletons). Root = active skill known from the start (what allies already had);
  tiers 2-3 need ally level 3/6 and a point (one every 2 levels). 13 passive perks via `AllyProgress` damage
  hooks and one line in `Char.attack` (`AllyTree.onHit`). New creature: `species(key, ...)` + `speciesKey`.
- Allies use their active skills on their own when it makes sense (`AllyTree.auto`, from `AllyData.act`);
  passive stance only uses defensive ones; a checkbox per ally turns it off. Doesn't add orders, so unordered
  allies keep vanilla behaviour. Cooldowns moved to `AllyData` (old ones in `OrderBuff` still read).
- `WndSkillTree` (opened as `AllySkills.WndAllySkills`): one column per branch, tap a node to read/learn/use;
  tighter layout without legend on short (landscape) screens.
- Saves: learned nodes in `AllyData` ("branch:tier"); older allies keep their roots and get their points.
## Bug reports and quick dev menu (asked by Jose 2026-12-22)
- `fork/report/BugReport`: writes the report (version, device, screen, hero, floor, seed, changed switches, last
  messages, crash) and the address of a pre-filled GitHub issue (`ForkLinks.NEW_ISSUE`). There is no GitHub token in the
  game: the player publishes the issue from their browser. Issues must be enabled in the repository settings. The home
  folder is removed from the text, and the address is kept short enough for GitHub.
- `fork/report/WndBugReport`: shows the report before opening it, or copies it. Opened from the in-game menu (`WndGame`)
  and the title screen (`TitleScene`, bottom left).
- Crashes: `AndroidLauncher` and the desktop's `ForkCrashHandler` call `BugReport.crashed` while the run is still in memory; it is
  kept in `fork_last_crash.txt` until reported. `AndroidCrashHandler` has a "Report on GitHub" button, and the PC crash
  dialog opens the issue instead of an email.
- `fork/dev/DevTag`: purple tag under the enemy counter that opens the dev menu; hook in `MenuPane`. Only while the dev
  menu switch is on.

## Design review: nothing blocked, nothing lost (asked by Jose 2026-12-22)
- `fork/quests/Placement`: characters that never move only stand where the hero can walk to (no key, secret door
  or fire needed) and never plug a corridor, a door or the stairs. `QuestNPC.freeCell` tries this first; also used by
  captives, Wand Guards, the captured shopkeeper and the regions' stationary enemies. `Placement.onSwitch`
  (`Dungeon.switchLevel`) moves badly placed characters next to the hero on floors from older saves.
- `fork/quests/RewardParcel`: "pick one" rewards are an item in the pack; closing the window no longer loses them.
  Region, zone and colossus prizes, relic trader, alchemist, echo shards, lost adventurer. Oath perks not picked yet
  are kept in the run (`perks_owed`) and offered again.
- `ZoneGates.repair`: on every main floor entered, a missing or unreachable gate is placed again, and a lost key,
  fire potion or second bomb is left next to the hero (once per run). New gates always come with what opens them.
- Quest targets that vanish without dying count as done (`Mob.destroy` hook, `QuestMark.checkLost`).
- Characters whose floor was passed without them appearing wait on the next new floor, one per floor
  (`ForkWorld.due`). Echo portals of skipped regions open later, so the five shards can always be found.
- The offering altar lets the player choose which cursed item to give. The Hunter's offer is no longer re-rolled.
- Journal: progress of each quest, oath and perks earned; traders listed apart. Floor numbers shown everywhere count
  the new regions (saved games, rankings, hero window, journal notes, beacons, heirloom).
- All fork texts have a Spanish version.
- Performance: fork switches are read from the preferences once, not several times per enemy and turn; mud draws a
  quarter of the particles.
- To add an NPC: one line in `ForkQuests.Npc`, a floor in `pickExtra`, a switch in `ForkSettings` and its texts.
  `ForkWorld` places it and the journal lists it.

## Fewer taps, and items that grow (second interface review, asked by Jose 2026-12-22)
- `fork/ui/ItemGrowth`: level, experience and what makes each item grow. Artifacts, Spirit Bow, summoning staffs, wand of
  conjuration and weapon masteries. A new artifact needs its threshold there and a `how_<class>` text, unless it extends
  `ClassArtifact` or `DarkestArtifact`. Hooks: `Artifact` (exp, levelCap, upgrade), `Hero.earnExp`, `ItemSlot`. Switch ITEM_GROWTH.
- `fork/ui/ItemPanel` (hook in `WndInfoItem`): the above plus `ItemCompare`, one line against the worn weapon or armor. Switch ITEM_COMPARE.
- `Gem.socketInto`: "Socket gem" on weapons and armor with a free socket.
- `WndAllyOrders` and the whistle's window rebuilt as button grids; the level and gear window is gone, its texts are in the info button.

## Interface and accessibility pass (from the audit Jose approved 2026-12-22)
- `fork/ui/WindowScroll`: any window taller than the screen scrolls (drag or mouse wheel) instead of being cut off.
  Hooks in `Window` (resize, update, destroy) and `Button.releasePressed`. Windows that fit are untouched, and
  `WndTabbed` keeps its own layout. `WndOptions` buttons grow with their text.
- Pets wear clothes (asked by Jose): `fork/fate/PetSprites` and `custom/pet_*.png`, the animals' own sheets with a few
  pixels changed (rat neckerchief, crab boots and headscarf, bat bandana, salamander collar, spider vest, snake scarf).
- `fork/allies/AllyMark`: blue ring under every ally (hook in `CharSprite.draw`). Switch ALLY_MARKS.
  Also a green ring under neutral characters you can talk to (`isCharacter`; switch NPC_MARKS). A new `QuestNPC`
  gets it by itself; override `isObject` for altars and the like.
- Oil and ice are drawn as covered tiles (`PuddleParticle`); oil, ice and mud now lie under creatures and items
  (`ForkBlobs.onFloor`, hook in `GameScene.addBlobSprite`).
- `SocketMarks`: one shape per gem kind (`custom/gem_marks.png`), white dots for the grade.
- `fork/ui/ForkGuide`: guide pages for the fork's systems in the journal's guide tab (hook in `WndJournal.GuideTab`).
  Not part of `Document`, so they need no finding and do not change badges.
- Menu review (2026-12-22): `ForkSettings.Group` sorts switches by what the player meets, not by the mod they came from;
  the window shows an icon and how many are on. `ForkGuide` has sections (a new page needs a `Section`), with buttons
  over the list (`ForkGuide.Sections`). `WndGame` puts the less used buttons in pairs.
- Updates: `fork/update/ForkUpdateButton` (main menu) and `WndForkUpdate` (percentage, size, speed, time left).
  `ForkUpdateHook` reads them from Android's DownloadManager; `DownloadSpeed` averages the last 5 seconds.
- "New content" window (`WndForkSettings`): entry in the in-game menu, "Restore defaults", and * on what only
  affects new games. New group "Interface" with ALLY_MARKS and BIG_NUMBERS (`fork/ui/HudText`, off by default).
- `QuestNPC.onlyIf`: options you cannot pay for are shown disabled.
- The pressure bar has a larger touch area, and gem descriptions are shorter.

## Content from other Pixel Dungeon mods (asked by Jose 2026-12-21, "de fácil a difícil")
Switches are spread over the groups of `ForkSettings` by topic. Sources are GPL-3.0; their sheets are in
`assets/custom/mods/`.
- Renewed PD: seven weapons (`fork/items/weapons`), three enchantments and two glyphs, thrown melee weapons that
  attack, starting gift (`START_GIFT`, also given to saved runs), third subclasses (`fork/classes/ThirdSubs`).
- Summoning PD: five wands (`fork/items/wands`), four bombs (`fork/items/bombs`), fifteen summoning staffs
  (`fork/items/staffs`), the Conjurer and the Abyss.
- Remixed: Gnoll, Doctor and High Priest. RKPD2: Rat King. All in `fork/classes/mods`.
- `HeroClass.is(cls)`: the Rat King counts as the six original classes, so SPD checks like
  `heroClass == HeroClass.MAGE` now read `heroClass.is(HeroClass.MAGE)`. **When merging a new SPD version, change any
  new check of that kind too.**
- Hero selection has up to three rows; its layout is computed from the number of classes.
- Helmet and shield slots (`fork/items/gear`, `Belongings.helmet/shield`) and equipment sets (`GearSet`).
- Fame ranks (`fork/fate/Fame`) and mercenaries (`fork/fate/Mercenary`, `fork/quests/Recruiter`).
- The infinite Abyss (`fork/abyss`): branch 20, depth 27 and on. `Abyss.openStairs` adds the way in on the Amulet's
  floor, new or loaded. `Abyss.mult` (+4% per floor) goes through `AscensionChallenge.statModifier`, so health,
  damage, armor, accuracy and evasion grow together and nothing has a hard limit.
- `ForkWorld.onDescent`: the five new regions and the Abyss get the food, upgrades, strength potions and styli of a
  normal floor (hook in `Level.create`). Until now only SPD's own floors did.

## Living dungeon, weapon families and bigger floors (ideas from Soulash and similar games, approved by Jose 2026-12-22)
Ideas only: no art, text or code comes from those games. Code in `fork/living/`, switches in the group "Living dungeon"
(`ForkSettings.Group.LIVING`), guide pages LIVING and MASTERY. Applies to runs in progress, except to floors already made.
- `BigFloors`: standard rooms x1.9 and larger room sizes give about 45% more walkable cells, x1.3 enemies, one more
  item. Hunger runs at 0.7. Switches BIG_FLOORS and SLOW_HUNGER.
- `Masteries`: nine weapon families, ranks at 8/25/50 kills. A new weapon needs its line in the names map.
- `weapons/`: twelve weapons (tiers 2 to 5) so that every family has several. Recolored sprites, row 14 of
  `items_custom.png`; they enter the loot through `ForkLoot`.
- `FloorWeather`, `LightSpots` (torches and sunbeams), `FloorEvents` (herd, plague nest, shop raid; at most one per
  region), `TwinAltar` (once per run), `BossLegacy` (choice after each boss, for the next region).
- `LootBearer` (enemies using floor loot), `BeastBait`, `FriendlyFire` (cunning enemies spare their own side),
  `Factions` (reputation and truces), `Rival` (trade, hire or fight; stays on its floor unless
  hired, `sendStraysAway` clears the ones that piled up in saves up to v2.0).
- Oath PENANCE and perks WILDFIRE, RIPOSTE and SHOCKWAVE; the heirloom tells its owner's story; the fallen echo marks
  the species that killed the last hero.
- Dev menu: `DevLiving` has a button for each of the events and characters.

## Route map (asked by Jose 2026-12-22)
Code in `fork/route/`, switch ROUTE_MAP (Interface). Opens from the floor number in the menu pane and from the game menu.
- `RouteMap`: floors visited come from `Dungeon.generatedLevels`; the stairs taken are saved in `ForkQuests` as
  `way_a_b` keys (hook at the end of `Dungeon.switchLevel`). Runs from before get them worked out once from the order of
  their floors. A new path or region must be added to `RouteMap.above` and drawn in `WndRouteMap`.
- `RouteLog` (2026-12-23): people met, bosses beaten or left alive, alchemy pots and unfinished quests/keys of each
  floor. Saved in `ForkQuests` as `met_<floor>_<class>`, `slain_<floor>_<class>` and `pot_<floor>` (hooks in
  `Hero.checkVisibleMobs` and `ForkHooks.mobDied`). Older runs: `workOut` reads each saved floor once, looking for
  characters on cells already seen. Who counts as a character: `AllyMark.isCharacter`. A new region or zone needs its
  color in `WndRouteMap.color`, and its boss in `RouteLog.boss` if it is a zone.
- `MapTravel`: travel to a visited floor for one scroll of teleportation, scroll of passage or beacon of returning. Not
  from a locked floor, the mine, the vault or while carrying the Amulet, and never into quest areas or echoes.

## Alchemy recipes (Jose, 2026-12-22: "Las 14 de una vez")
Code in `fork/alchemy/`, switch ALCHEMY (Items). Works in runs already in progress. Icons: slots 224-244 of `items_custom.png`.
- `ForkRecipes`: the 14 recipes (`ALL`) and their page in the alchemy guide (`guide()`, a tenth button in
  `WndJournal.AlchemyTab`). It isn't a page of `Document.ALCHEMY_GUIDE`, because those drop in the dungeon and count for
  badges. Each recipe also needs the switches of the systems it uses. SPD hooks: `Recipe.findRecipes`,
  `Recipe.usableInRecipe`, `AlchemyScene.populate`, `QuickRecipe.getRecipes`.
- Summoning staffs, helmets and shields can go in the pot, but never worn, cursed or possibly cursed.
- Pact sap raises a staff to +3 (`SummonStaff.sapLevels`): it only counts in `buffedLvl`, and real upgrades replace it.
- Blade oil acts as a grade 2 gem for 50 hits, and does nothing for a gem kind the weapon already has. It shares
  `Sockets.proc` with weapon gems and with collars that carry a gem (`AllyProgress.attackProc`).
- Weather bottle: `FloorWeather.brew` keeps kind, floor and end turn in `ForkQuests`, and wins over the schedule.
- `PortableBarrel.Placed` can be picked up again, so it never blocks a corridor, and opens cracked walls like a bomb.

## Bond vision and loot-fetching allies (asked by Jose 2026-12-22)
- `fork/allies/AllySenses`: from ally level 3 you always see your allies and the cells around them, like mind
  vision locked on them (one-line hooks in `Level.updateFieldOfView` and `Dungeon.observe`).
- At ally level 10, allies told to roam pick up loot you haven't seen yet (plain heaps only: no shops, chests,
  keys, dew or the Amulet), up to 6 stacks, and bring it back; next to you, gold and energy are added and
  items go to your bag (or at your feet if full). Carried loot is saved in `AllyData.loot` and dropped if it dies.
- Both work at once in saved games (they only read the ally's level).

## 40-slot backpack with penalties, and token pouch (asked by Jose 2026-12-22)
- `fork/hero/Burden`, switch BIG_BACKPACK (Items): 40 slots, the first 25 free, then three tiers of five with less
  evasion, faster hunger and less speed. All the numbers are in the tables at the top of the class. Only slots of the
  main backpack count, and they are counted each time, so the buff never holds state that could be wrong in a save.
- Shown by `fork/ui/BurdenBar` (backpack window), colored lines on the slots (`InventorySlot.burden`), a buff icon (slot 1
  of the custom buff sheets) and a cell in the hero window. `WndBag.fitSlots` picks the columns that give the biggest
  slots on each screen; the desktop pane (`InventoryPane`) gets more rows as the backpack fills up.
- `fork/items/bags/TokenPouch`, switch TOKEN_POUCH (Items): given in `ForkHooks.levelSwitched`, so old runs get it too.
  A new kind of token only needs to be added to `TokenPouch.holds` (check that `capacity` is still enough). It is always
  the last bag of `Belongings.getBags`. Never given inside the Imp's vault or while the inventory is lost.
- The other bags grow by the same 20 slots (asked by Jose 2026-12-25): the potion, scroll, seed and wand bags hold
  `19 + ForkHooks.extraBackpackSlots()` (one-line hooks in their `capacity`), and the token pouch as much, never under its
  20. With the bag's own slot that is 40, like the backpack, so `WndBag.fitSlots` lays out every tab the same
  (`ForkUi.mostBagSlots` also counts a bag left over-full when the switch goes off) and `InventoryPane` grows for any bag
  (`ForkUi.bagSlots`). Bags still weigh nothing for `Burden`.

## Recycling gear and moving enchantments (asked by Jose 2026-12-22)
- Alchemy `ForkRecipes.MeltPiece`: one melee weapon or armor (not worn, not cursed, not class armor, unique,
  mage's staff or summon staff) melts into liquid metal like helmets/shields; its gems come back intact and a good
  enchantment or glyph becomes a `fork/fate/EnchantEssence` ("rune"), which you APPLY to another weapon/armor
  (replaces its enchantment, keeps upgrades, gems and blessings; not hardened). An armor's broken seal comes back.
- Blacksmith `SmithSockets.transferSelector`: move a good enchantment/glyph from one piece to another of the same
  type for 750 favor; hardening moves with it; the old piece is left plain.
- `Relic.bless`: blessings use `upgrade(true)` on pieces with a good enchantment/glyph, so a blessing never removes
  it (Jose: relics must not risk the enchantment like a scroll of upgrade).

## Gas control rooms (asked by Jose 2026-12-22)
Switch GAS_CONTROL (Zones). Every floor with endless gas (`GasVent` in the Quarantine Ward, SPD's `ToxicGasRoom`) gets one.
- `fork/zones/GasControl`: `ensure` (from `ForkWorld.retrofit`) digs the room into solid rock on saved floors, or leaves the
  panel in the open if there is no space; `shut` removes the sources, clears the gas and leaves closed grates.
  A new kind of endless gas only has to be added to `SOURCES`.
- `GasControlRoom` is the room for new floors. Hooks: `RegularLevel.initRooms`, `QuarantineLevel.initRooms`.
- `GasKeeper` scales with `Dungeon.scalingDepth()`; `GasPanel` works once no hostile keeper is left on the floor.
  Sprites: SPD's guard recoloured (`custom/fork_gas_keeper.png`) and SPD's pylon.

## Books, parries, relics, dragons, temple and rivals (Jose, 2026-12-22: "Todo menos los héroes")
From ARranged, Cursed and Magic Ling Pixel Dungeon (GPL-3.0), rewritten for this base; sprites in `custom/mods/` and slots 256-314 of
`items_custom.png` (now 256x512: `CUST_TX_HEIGHT` in `ItemSpriteSheet`). Loot, floors and deaths go through `fork/items/Extras`.
- `fork/items/books` (SPELL_BOOKS): one shared rest of 100 turns (`SpellBook.Rest`) and a `price()` per book (Jose: books need a
  downside). Prices in health never kill. `Books.power()` grows three times slower past level 30.
- `VineRope`, `trinkets/ForkTrinkets` (15), `spells/` (Barricade, XRay, WeaponEvolution).
- `gear/Parry`: button on every shield; stops 75% (50% with a slow or long weapon) and strikes back; 5 turns of rest. 8 shields. The shield stays up until the next action (`TargetActTriggerBuff`).
- `wands/CursedWands` (6), `artifacts/cursed` (3), 5 more `fate/Uniques`, `DragonPendant` + `allies/Dragon` (uses AllyData).
  The five pendants fuse into `DragonPendant.Five`, an ability (`Dragon.Kind.FIVE`, art in `custom/mods/dragon_five.png`); each one found adds 2% to the
  chance of the next (4% per floor at first).
- `fork/temple`: `TempleLevel` (branch 8), floors 7-9 and 17-19 or the next new one; `Chambers` has 13 kinds; `TempleThread` always leads out.
- `fork/rivals`: `RivalBoss` warns with red cells before strong blows; `RivalArena` is branch 8 at depths 5, 15, 20 and 25.
- `fork/rush` (branch 9, picked with `RushButton`): 19 stages, then endless with `Rush.mult`. A new boss is one line in `STAGES`.

## Nods to famous games (Jose, 2026-12-22: "Perfecto" to the list of 26)
Items that wink at famous games, with our own names and drawings (never the originals: the repository is public). All in `fork/nods`, switch NODS.
- `Nods`: the enum of the 26, the draw (two of each level 1-4 per run; level 5 always), state in ForkQuests (`nod_<id>`: 0 out, 1 waiting,
  2 placed, 3 won; `nodat_<id>` is the display floor it waits for) and every hook. The draw is lazy, so saved runs get theirs on the floors ahead.
- `NodRooms` places at most one challenge per new main-path floor (`Living.mainFloor`); no room means the next floor. `Dig` lays rooms out from
  their door and shares the digging with `GasControl.dig`.
- `NodProps`: things you tap (they may sit in a wall cell: `Dig.faces`) and people. `Placement.onSwitch` leaves `Prop` alone.
- `NodMobs`: `Foe` scales with `Dungeon.scalingDepth()`; `tough() >= 1` is a mini boss; `prize()` drops the first time.
- `NodItems` (used, eaten, thrown), `NodGear` (weapons, helmet), `NodRelics` (work from the backpack; `Nods.look` reads the pack once a turn).
- The cacao race: `NodRelics.Race` works out the way (no traps) each turn, and `RaceMark` draws it over the fog with the floating emerald
  (`GameScene.overFog`). A lost race fills its hourglass again; a won one lets the next floor have another, up to `Cacao.due`.
- The diamond pick only digs where rock or already reachable floor lies behind (`DiamondPick.refusal`), so locked and secret rooms stay shut.
- Sprites: slots 315-346 of `items_custom.png` and `custom/nods.png`; enemies are existing sheets recoloured in `resetColor()`.
- To add one: a line in `Nod`, its case in `NodRooms.place` (or a hook), its texts (`hint_`, `q_nod_`), and it shows in the dev menu and journal.
  A prize that is learnt rather than carried (the shout) extends `fork/skills/Skill`: `Nods.win` teaches it instead of dropping it.

## Learned abilities (v2.2.1; kinds, button and most of the list since v2.4, Jose 2026-12-26)
What is the hero's for good once completed is an ability, not an item. Food, gear, gadgets that can be lost, fed or spent (cardboard box,
spellbooks), and Ilsa's compass (its price depends on carrying it) stay items.
- `fork/skills/Skill.kind()`: `ACTIVE` (Use), `TOGGLE` (`isOn`, Turn on / Turn off) and `PASSIVE` (`PassiveSkill`, no buttons and no
  quickslot). Active: `CommandWhistle`, `NodItems.WarCry/Cannon/Gfb/Flask/ImpostorPass`, `CeremonialDagger`, `RoyalCrown`, `NodRelics.Cacao`
  once whole (passive before). Toggle: `Lantern`, `DragonPendant.Five`. Passive: `NodRelics.Rope/Dongfus/Ochre`, `Keepsake`.
- It is still an `Item` so that a quickslot can hold it, but it never enters a bag: `collect()` teaches it (`Skills.learn`), so picking it
  up, a reward, the dev menu and old saves all end up in the same place; learning it twice calls `absorb`. Rest: `restAfterUse`, `rested`;
  once per floor: `useHere`, `usedHere`. `state()` is its line in the menu, `ready()` dims its button, `tick` runs each turn.
- `fork/skills/Skills` is the hero's buff that holds them for the run (revivePersists, saved with their quickslot positions). It has no
  buff icon. `SkillsIndicator` is the button at the edge of the screen (key B, `ForkUi.placeStyleTag`; beside the combat style's when the
  screen is low, and `ForkUi.fitLog` narrows the messages then), hidden with no abilities. It opens `WndSkills`, one section per kind.
- `fork/items/DragonBond`: the dragon's rest, level and tree, shared by the five pendants (items) and the fused one (ability).
- Hook: `Belongings.contains` counts known abilities (`ForkHooks.knows`), so quickslots and `WndUseItem` accept them.
- Old saves: the classes keep their names, so `Bag.restoreFromBundle -> Skill.collect` moves them out of the backpack with their rest
  and quickslot; `Skills.adopt` (`ForkHooks.heroLoaded`) picks up what was inside another bag, like the keepsake in the token pouch.
- Trinkets at +3 (Jose 2026-12-26): `Trinket.collect` hands them to `fork/items/trinkets/TrinketSkill`, one ability per kind of trinket
  that holds the trinket itself with its state. `PASSIVE` with no drawback, `TOGGLE` with one (`TrinketForge.hasDrawback`; one turn and
  100 turns of rest per switch, so that the drawback can't be dodged), `PASSIVE` again once reforged; the gem necklace is `ACTIVE`, to
  change its ring. They take no quickslot by themselves. Every effect reads the trinket through `ForkHooks.trinket(Class)` (on as an
  ability, or else in the backpack): never `belongings.getItem`, which no longer finds a +3 one. They can't be transmuted or turned into
  energy any more, and the forge lists them in a window. A new trinket needs its short line in `trinketskill.<class>`, which TextsTest
  asks for. Tests: `TrinketSkillsTest`.
- A new one: extend `Skill` or `PassiveSkill`, give it with `Skills.learn`, add it to `SkillsTest` (`tools/checks`), to the guide page
  `ABILITIES` and to "Habilidades aprendidas" in the README.

## Time Shifter / Cronomante (asked by Jose 2026-12-26)
A melee class of our own, inspired by Wakfu's Xelor. Everything is in `fork/classes/time/`; behind the "more classes" switch.
- `Hours`: the buff with the state (hours, sand, windings, tick or tock, the last 5 turns) and most hooks. Every number is a constant there.
- `Decay`: every weapon that isn't `unique` deals 25% more and wears out (`Weapon.forkWear`, 0 to 1), thrown ones through their own
  durability. It breaks in `Hours.blowTime`, when the blow is over: never in the middle of an attack. No repair. Sand grows with tier and level.
- `Leap`: throwing (`EquipableItem.cast`) pierces and carries the hero along. Never onto a trap, fire or a chasm. "Just throw" skips it.
- `MinuteHand`: unique, tier 1 to 3 with the hero's level, can't be transmuted (`ForkHooks.keepsShape`). Its icon is dark before a tick and
  blue before a tock: `image()` asks `Hours.showsTock`, so anything that changes `nextIsTock()` must call `refresh()`.
- No critical hits (`Hours.canCrit`), surprise attacks stay. Any new effect that makes a hit stronger at random must ask it (today: `Uniques.Power.CRITICAL` and the fist mastery).
- `LeapFx`: how that looks. He crumbles into sand, leaves fading copies in the free cells of the line and forms again; Rewind is the same run backwards over the cells he walked (`Hours.wayBack`). It only draws, so it never decides or delays anything.
- `TimeSkills` (learned abilities), `WndSand` (what sand buys), `TimeGlass` (the hourglass: refills, bags, building one, blows that don't end
  the freeze through `Invisibility.dispel`), `TimeAbilities` (armor), `Timekeeper` (the notes of the hourglass's maker, in the journal).
- Rewind forgets the past when the floor changes or a boss room locks or opens. Hours don't come back where health doesn't.
- Story: the clockmaker's sister was the Necromancer's wife. Each appears in the other's farewell, mission or ending; keep both in step.
- Sprites: Remixed Pixel Dungeon's layers and SPD's items, recoloured (`custom/time_shifter.png`).
- Floor loot leaves about 19 sand every 5 floors. With the same upgrades the Minute Hand hits like the Warrior's found weapons.

## Interface styles and menu backgrounds (asked by Jose 2026-12-26: "more interface designs so players can choose", "kind of what Terraria does")
- **Styles** (`fork/ui/InterfaceStyle`, 9 with SPD's): only pictures and slot colours change, every piece stays where it was. SPD keeps asking
  for its own files, and `TextureSwap` (hook in `TextureCache`) loads the style's when the texture is made, so it costs nothing while playing.
  The sheets in `custom/styles/` are made from SPD's by `tools/fork/interface_styles.py`: **run it again if SPD changes chrome, status_pane,
  toolbar, menu_button, menu_pane, boss_hp or talent_button.** Bars, icons and keys look the same in all. Marble: Remixed's chrome_marble.
- **Backgrounds** (`fork/ui/TitleScenery` moves them, `TitlePlace` lists them): the surface and the ten regions, three 512x256 layers each, made
  from the region's own tiles by `tools/fork/title_scenes.py` (run it again if a tileset changes). A day lasts 3 minutes and starts at the
  phone's hour. "Changing" takes the next place each time the menu opens and at each midnight; "Classic" is SPD's `TitleBackground`, which keeps
  its code and only steps aside. Menus with text on the background darken it.
- Chosen in Settings > Interface and in New content > Interface; saved like any other setting, so backups carry them. Profiles don't touch them.
- A new one of either: a line in the enum and in the script, its name in both text files.

## Combat styles (asked by Jose 2026-12-22)
- `fork/hero/CombatStyle`, switch `COMBAT_STYLES`, on by default: one special attack per class, with a price and a recharge. It replaces
  `DualStrike`: the Champion's second weapon is now part of the Duelist's style.
- The buff holds the state (`armed`, `cooldown`, `automatic`, and the Rat King's `chosen`). It is made on the first tap, so old saves need nothing.
- Melee styles go through `CombatStyle.attack` in `Hero.onAttackComplete`, so abilities never use them; bows through `arrowLanded` in
  `SpiritArrow.onThrow`; wands through `startZap`, `overloadLevels` and `endZap` in `Wand`.
- A style is only spent when it hits and its condition is met. Additional blows (`extraBlow`) have weaker enchantments and don't spend empowers.
- `StyleIndicator` is the button (key V), `WndCombatStyle` its explanation. A new class needs a line in `Style`, its case and its texts.

## Terrain, immunities and glyphs (asked by Jose 2026-12-22)
- `fork/zones/LavaWalk`: whoever fire can't hurt walks on lava, only on the hero's side. The hero's path counts how long a potion lasts
  (`turnsLeft`), and allies leave the lava when under 10 turns of protection are left. Enemies path as before.
- Without the Brimstone glyph in the run (`brimstoneFound`), lava pushes heaps ashore (`washAshore`) and each floor of the Rifts gives an
  Elixir of Dragon's Blood (ForkQuests `lava_elixir_<depth>`).
- `fork/elements/GlyphTerrain`, switch `GLYPH_TERRAIN`: Flow against ice and currents, Stone against shoves, Entanglement against mud,
  Potential against electricity. Allies share these and the hero's immunity to blobs, burning, cold and corrosion (hook in `Char.isImmune`).
  A new terrain should ask it before harming a char.

## Nothing is lost by leaving (Jose, 2026-12-22: "Prueba si salir durante diálogos o cuadros hace que pierdas oportunidades")
- `fork/quests/PendingUse`: an item that leaves the backpack before its window asks something is held here and saved with the run. Any time
  spent by the hero (`Hero.spend`) means it was used; if the window is gone (load, or a redrawn screen) it goes back. Scrolls cast by an
  unstable spell or the spellbook are read again instead (`ExploitHandler`). A new item that detaches first and asks later must call `hold`.
- `ForkHooks.windowsRestored` runs when the game screen is made again: offers with no window left are made again.
- `SlipperyIce.slid` stops the hero's walk when the ice takes them twice to the same cell on one way.

## Infinitive gauntlet (asked by Jose 2026-12-23)
- `fork/fate/Gauntlet`, switches GEMS and ALCHEMY: an artifact with five sockets, one per kind of gem (`Sockets.set` never
  leaves two of a kind). Made in the pot from five identified, uncursed, unworn rings, repeats allowed (`ForkRecipes`).
  Its level starts at the sum of the rings' levels (max +10) and grows every two snaps.
- Each gem gives its weapon and its armor effect at once, at 50% (+5% per level) of the usual strength, without resonance:
  `Sockets.proc`, `Sockets.soften` and `Sockets.effectText` take that share. It adds to the gems of the gear.
- Snap (all five gems): half of the visible enemies, rounded up, die; bosses, minibosses and whatever is immune to Grim lose
  10% of their maximum health instead. Costs half of the current health; recharge 600 turns at +0, 300 at +10.
- Icon: slot 348 of `items_custom.png`.

## Trinket forge (asked by Jose 2026-12-23)
- `fork/living/TrinketForge`, switch TRINKET_FORGE: one per run on a floor from 16 to 24 (`ForkQuests.pickForge`; saves already
  past it get it on the next new floor). Takes the drawback out of a +3 trinket for good and 30% of the maximum health
  (`forge_uses`, read by `Hero.updateHT`). Works again with another trinket, for 30% of what is left.
- `Trinket.reforged` is saved with the trinket and kept by transmutation. Each trinket reads it where its drawback happens;
  `TrinketForge.numbers` lists the 15 that have one, and a new trinket with a drawback needs a line there and a `stats_` text.
- Shard of oblivion: reforged, equipment is identified as usual and its loot bonus counts at least two items.

## Five-slot pot and recipes you can tap (asked by Jose 2026-12-23)
- `AlchemyScene`: 5 inputs in two columns (3 + 2). SPD's own recipes still take 1 to 3 things (`Recipe.findRecipes`).
- `QuickRecipe`: in the pot's guide, tapping any part of a recipe fills the slots (`AlchemyScene.fill`) with what the hero has,
  the least upgraded items first (`ForkRecipes.choose`), and the line above the slots says what is missing. Unidentified items
  of a specific kind are never picked. Holding an item, or tapping a recipe you have nothing for, shows its description.
- The guide next to the pot (wide screens) keeps its scroll position when the pot changes.

## Stacking ankhs and the radiant ankh (asked by Jose 2026-12-23)
- `Ankh` stacks, blessed and unblessed apart (`isSimilar`). Loose ankhs in saved games join when the bag loads. A waterskin or
  a well of health blesses one of the stack.
- `fork/alchemy/RadiantAnkh`, switch ALCHEMY for the recipe: two ankhs (blessed or not) and a sungrass seed, 8 energy. Like a
  blessed ankh, but at full health and blinding visible enemies for 5 turns. It costs two lives and gives one, on purpose:
  the game was already easy. `Ankh.reviveOrder` spends blessed ankhs first, then radiant, then unblessed.
- Icon: slot 349 of `items_custom.png`.

## Balance patch and run log (asked by Jose 2026-12-23: "un parche de buffs y nerfs", decided with data)
- `fork/regions/RegionStrength`: common enemies are 1.25 to 1.7 times stronger from floor 11 on, by region. It and
  `ForkOverlevel` do not add up, the larger one counts (`ForkOverlevel.withRegion`, in `AscensionChallenge.statModifier`).
  Not for bosses, mini-bosses, the boss rush or the ascent; half for the new regions' mid-tier enemies. Enemies already on
  saved floors get their health when loaded (`Mob` bundle key `fork_region_strength`). Switch REGION_STRENGTH.
- The new regions' casters (`RegionMob.zapDamage`) follow the modifier too, like SPD's.
- Amethyst in a weapon heals half as much (`Sockets.healPct`, at most 25%). `SpiderElite` and, above depth 10,
  `GasKeeper` have less health and damage.
- `fork/report/RunLog`: notes of each floor, saved with the run, last 10 finished runs in `fork_run_logs.dat`.
  `WndRunLog` shows, copies and shares them. Switch RUN_LOG. `RunLogSender` can send them to a Firebase database after asking
  the player; it does nothing while its address is empty.
- The database's rules let in 10 runs an hour at most, through `gates` (`tools/fork/runlog-rules/`, `BALANCE.md`).
- Why these numbers, the log's format and how to measure again: `docs/fork/BALANCE.md`.

## Tutorial (asked by Jose 2026-12-23: one or two floors, with its own badge)
- `fork/tutorial/`: a run of its own on branch 21, always with the Warrior. `Tutorial` has the ways in and out,
  `TutorialLevel` the two floors, `TutorialBanner` the goal at the top of the screen (tap it to read the lesson again).
- Each room is a constant of `TutorialLevel`; `finished()` says when its gate opens and `restock()` gives back what it
  needs if it gets lost. Its texts are `f<floor>r<room>` plus `_text` and `_goal`. A room whose feature is switched off
  asks for nothing.
- `Hero.die` takes the hero back to the start of the room (`Tutorial.saved`). Leaving or finishing deletes the save, so it never
  reaches the rankings, heirlooms or run log. It has no pressure, day and night or other trackers of a real run.
- Offered by `WelcomeScene` on a new install and by `TutorialButton` on the hero screen; the second floor can be played alone.
- The rats on the oil (`TutorialLevel.Sleeper`) only wake up when hurt, and `BeastCall` is off here: its helpers appeared behind the gate.
  No enemy is cunning in the tutorial (`MobTraits.isCunning`), so none dodges fire or calls for help, whatever the switches.
- The statue's room teaches the toolbar's magnifying glass (tap it, then the statue); pressing and holding counts too.
- The key's room marks with `EMPTY_SP` the three tiles from which a search finds its hidden door (`TutorialLevel.hidden()`),
  also in saves made before (`restoreFromBundle`). A search on purpose that finds nothing there (`Hero.search` ->
  `ForkHooks.searchedNothing`) says where to stand.
  `tools/bot` `mode=tutorial` plays it with real taps and `TutorialTest` checks the enemies.
- Press and hold on the map (`CellSelector.updateHold`, `GameScene.examineCell`) examines a tile in every run, not only here.
- `RetryButton` puts the room back as it was: when the hero first can act in a room it copies the run's two save files
  (`retry-game1.dat`, `retry-level1.dat`, one pair per floor), and retrying copies them back and loads the run. `TutorialLevel.kept` is the room kept. A save whose room began without this button (`whole` is false) has no start to go back to, so `TutorialLevel.remake` makes the floor again up to that room.
- The oil room has a chasm nobody falls into (`Tutorial.noJump`); `bridge()` crosses it once the oil has burned or the rats are dead.
- `WndLesson` shows each room's explanation with a row of pictures; a new room needs its case in `pictures()`.
- Badge `TUTORIAL`, the first one in `custom/badges_custom.png` (`BadgeBanner` could not draw badges of that sheet).

## Well of Transmutation fix (reported by Jose 2026-12-23)
- `WellWater.affectCell` only looked for the waters of health and awareness, so `WaterOfTransmutation` never ran. A new kind of
  water must be added to that list. The well follows the scroll's rules (`ScrollOfTransmutation.canChange`): a set of thrown
  weapons changes whole, a mage's staff keeps its body, other stacks change one item.
- An item a well refuses no longer bounces into the chasm around a secret well.

## Farewell (asked by Jose 2026-12-23: loved ones see the hero off, once the tutorial is completed)
- `fork/farewell/`: new runs start on branch 22, depth 1, if the badge `TUTORIAL` is unlocked. Switch `FAREWELL`.
  `Farewell` has the ways in and out, `FarewellScene` a map drawn with letters and the people of each hero, `Guest` the people.
- To change a place or its people, edit `FarewellScene`; texts are `fork.farewell.guest.<id>_name/_desc/_text/_again` and, for those
  who ask for something, `_yes`. A hero without a scene just starts on floor 1.
- It is outside the dungeon: no trackers, run log, route map or deepest floor, and its stairs only go down. SPD's introduction
  waits until floor 1.
- Saying yes to an errand sets `ForkQuests` `errand_<hero class>` to 1; what happens next in the dungeon is not here.
- Beasts and the Elf's village never speak: their texts tell what they do.

## Clearer magic wells (asked by Jose 2026-12-23)
- `fork/elements/WellDecor`: each kind of well tints its water and has its own surroundings (flowers, candles, ritual circle), drawn
  from the blob and never saved, so runs in progress get them too. It fades once the water is used. Sheet `custom/well_decor.png`,
  made only from SPD's own art. A new kind of well needs a block there and its `welldecor.*` text.
- `WndInfoCell` names the kind of well and says how to use it. The well of transmutation is now a landmark in the journal, and
  stepping on it opens the backpack to choose the item.

## The well of transmutation improves small items (asked by Jose 2026-12-26)
- `WaterOfTransmutation.give`: a gem gains a grade, and up to `STACK` (3) potions or scrolls of a stack become exotic. The
  Scroll of Transmutation keeps its own rules. Three because one exotic potion costs only a little energy in the pot.
- Nothing comes back worse: flawless gems become another kind, exotic potions and scrolls another exotic one (as common as
  their regular versions). Enchantment and Mastery are refused, they can't be got that way either.

## Badges in constellations (asked by Jose 2026-12-23: like Minecraft's advancements, joined as a constellation)
- `fork/badges/`: `SkyMap` says where each badge sits and which ones it is joined to, `BadgeSky` draws it in the journal
  ("Overall" in a run, the whole tab from the main menu). "This run" and the rankings keep SPD's grid.
- Links are only a guide. Nothing about how badges are earned or saved changed (`badges.dat`, same names), so players keep
  theirs. A locked badge can be read once a star next to it shines; the first of each constellation always can.
- **Adding a badge:** a line in `Badges.Badge` (`CUST+n`, next free slot of `badges_custom.png`: 39), its
  `badges$badge.<name>.title/desc` texts in both languages, and a `star(...)` line in `SkyMap`: position in steps from the
  center of its constellation (about -2.3 to 2.3) and the badges it is joined to, which must come before it. One without a
  `star` line shows up in the corner of the unnamed stars. After an SPD update, look there for its new badges.
- 38 new badges. `ForkBadges.earned` works out most of them every 5 turns from what the run already remembers, so runs in
  progress get them too. Those that leave no trace call `Badges.validateStory` on the spot: gas panel, temple treasure, snap.
- `ENDING_USED`, `ENDING_SURFACE`, `SAVED_ALL_RUN`, `SAVED_EVERYONE` and `ALL_HEROES_HOME` have a place, icon and text here, and
  are granted by the story scenes through `Badges.validateStory`, which can be called again without harm.
- Several at once (an old run) only show the banner of the first ones; all are named in the log.

## Story scenes (asked by Jose 2026-12-23: "como en Mystery Dungeon")
- `fork/cutscene/`: `Cutscene` is a full-screen window that plays a `Script`, a list of steps (walk, say, light, fade, pan...)
  acted by the game's own sprites (`Role`) on places drawn with letters or taken from `FarewellScene`. It needs no level and
  changes nothing in the run. A tap goes on; the button or going back skips the rest. Long texts are cut into pages by the box.
- `StoryScene` lists them all, says when each has happened and plays it. `replay()` is what the journal ("Story" tab of the
  adventuring notes) and the dev menu use, so runs in progress can watch the scenes of what they already did.
- **Adding one:** a class with a `script()` like `AldoScene`, its texts under that class in both message files, an entry in
  `StoryScene` (with `<name>_title`, `<name>_about` and the dev menu's `scene_<name>`), and `StoryScene.X.play(ending)` where it
  happens. Give any reward before playing it, since the app can be closed halfway.
- Texts must explain themselves: say who speaks, what happened and what they want, as if nothing else had been read.
- `DreamScene` plays before the farewell, once per hero (setting `fork_scene_dream_<HERO>`). **A new hero** needs a
  `FarewellScene`, who speaks (`speaker()`) and the texts `night_`, `dream_`, `said_`, `promise_` and `why_`.
- `EndingScene` is told from a `Tale`: who was helped, who was met and left below, what waited at home. `Tale.finish` keeps the
  last one of each ending in the settings and grants the story badges. **A new person of the story** goes in `Tale.PEOPLE`,
  `Tale.met`, `EndingScene.zone/spot/sprite`, and needs `back_<id>` and `below_<id>`.
- With the CUTSCENES switch off, the windows with the same outcome are shown instead.

## Underground look (asked by Jose 2026-12-25: waterfalls, pits, mossy walls and rock at the edges, citadels for the dwarves, nests in the caves)
- `fork/underground/Underground`: once a floor is made (`ForkFloor.decorate`, before anything looks for a free cell), the
  edges of ordinary rooms get alcoves cut into the rock (a pit, or a boulder, statue or pillar by region), thin waterfalls
  from a wall's face into a pool (`Waterfall`, a drawing-only blob on the wall cell, saved with the floor), and moss or rubble
  along the foot of the walls. How much of each, per region and for the fork's five regions, is the table in `Underground.Look`.
  Switch `UNDERGROUND` (Floors). Floors already made keep their look.
- It can't block a way: an alcove is only cut where there are two rows of rock behind and rock on both sides, so it opens
  onto one room only, and pools, moss and rubble only turn open floor into other open floor. Doors, stairs, wells, special,
  quest, entrance and exit rooms, custom tiles and cells with items, plants, traps, creatures or gas are left alone. No pits
  on the floor before a boss.
- `UndergroundRooms` (hook in `StandardRoom.createRoom`): at most one per floor, `NestRoom` on floors 11-14 (round cave,
  bowl of bones, straw rim, mossy boulders that never cut a door off) and `CitadelRoom` on 16-19 (yard, moat, keep with a
  gate and lamps in the middle of each side, statues in the hall). SPD's own room table is untouched.
- Only SPD's terrain and tiles are used, so the fork's recoloured region sheets work as they are and a Shattered update
  only matters here if it changes `Terrain` or `StandardRoom.createRoom`.
- `tools/checks` `UndergroundTest`: on many floors of every region the stairs down, every door of a nest or keep and every
  waterfall's pool are where they should be, each kind shows up, and nothing does with the switch off.

## Credits and licenses

- `fork/ForkCredits`: the other versions of Pixel Dungeon in the About screen (`AboutScene`). Everything, with its license and what
  comes from each one, is in `CREDITS.md`; the license texts ship in `assets/licenses/`. Anything new taken from someone else goes there.

## Holidays (asked by Jose 2026-12-26: a friend's idea, "one for every Holiday", worldwide, each item explaining its tradition)

- `fork/seasons`, switch `SEASONS` (Backpack and items). `Season` = the 26 holidays and their dates: SPD's nine still come from
  `utils/Holiday`, whose answer now passes through `ForkHooks.holiday` so that the food follows the player's choice; the ones
  that follow the moon come from tables that end in **2050** (`Season.Moon`). `WndSeasons` = the calendar, where one can be kept on
  all year (preference `fork_season`; daily runs ignore it).
- `Seasons.place` (hook in `Extras.place`) puts things on new floors only, with its own dice (`Dungeon.seedCurDepth() + 26121`), so
  the rest of the floor is the same with or without a holiday. Nothing goes behind secret doors or in rooms that need a key. What a
  run has already been given is kept in `ForkQuests` under `season_`.
- `SeasonItems` and `WorldItems` = the items, `SeasonProps` = the people, the tejo board, the doll, the chick and the candles.
  Pictures: slots 416 to 437 of `items_custom.png` and `custom/seasons.png`.
- **A new holiday** needs a line in `Season` (with `covers` and `image`), a case in `Seasons.place`, the class in `Seasons.all`, and
  texts `season.<id>` and `<id>_desc`. The description of its item tells the real tradition first, checked at a source, and then
  what the item does. Religious ones: no sacred objects as weapons, no jokes about the faith.
- `tools/checks` `SeasonsTest`: the dates, every year up to 2050, and that each thing is on the floors, once and within reach. The other
  checks run on a day with no holidays.

## Santa's workshop (part 2 of the seasonal events, asked by Jose 2026-12-26)

- `fork/workshop`, switch `WORKSHOP` (Heroes). A run of its own in branch **23**, on depths 2, 4, 6, 8 and 10 (floors 1 to 5), so SPD's
  own numbers by depth fit a short run. Started like the boss rush, from the options of the hero screen (`WndWorkshop.Button`,
  `Workshop.picked`). Open to everybody at Christmas, and to whoever has beaten a first boss the rest of the year.
- `WorkshopLevel` = floors 1 to 4, `BellHall` = Krampus. `WorkshopMobs`, `WorkshopProps` (elves, Santa, letters) and `Krampus`.
  `Belts` (factory belts and toy bombs), `Tracks` (snow) and `Stove` are blobs; `BeltTile` and `Stove.Look` draw them.
- What it unlocks is kept in the settings, not in the save: `workshop_elves` (one bit per elf), `workshop_caught`, `workshop_wins`,
  `workshop_nights` (wins on Krampus Night, everything x1.4). **The Santa and Krampus classes, when they exist, only have to look at
  `Workshop.wins() > 0` and `Workshop.nights() > 0`**, and the line `later` of `WndWorkshop.goals` goes away.
- `Skins` = looks for a class, a sheet and a portrait (hooks in `HeroClass.spritesheet` and `splashArt`). A new one is a line in
  `Skins.Skin`, its goal in `unlocked` and `goal`, and three texts. A debug build can wear them all.
- `ForkHooks.loadingArt` and `noIntro`: the loading screen has the workshop's picture, without SPD's texts on its regions.
- Pictures: `custom/workshop/`, slots 438 and 439 of `items_custom.png`, `splashes/skin_*.jpg` and `splashes/workshop.jpg`.
- `tools/checks`: `FloorsTest.workshop` walks it by its stairs, `WorkshopTest` checks that elves, Grumbler, letters, belts and
  enough upgrades are always there and that each look opens when it should.
