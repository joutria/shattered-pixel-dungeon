# Automatic checks

`.github/workflows/checks.yml` runs the tests in `tools/checks` on every pull request and on `master`.
They need neither Android nor a screen, and take about a minute:

```
./gradlew -p tools/checks test
```

Every check extends `Check`: **anything the game catches and reports while a check runs fails it**. On a phone those
errors become a crash report, a window that does nothing or a broken text, and the game keeps going, so a check
that ignored them would pass while the game breaks (`Headless.reported` holds them).

- **FloorsTest** plays no turns. It walks whole runs by their stairs (one per hero with every switch on, two as
  shipped, two with every switch off, two with each option profile, two that change profile on every floor, the tutorial,
  the boss rush and Santa's workshop), with the alternate paths and side areas.
  Each floor is made, entered, saved to disk and loaded again. It fails on any exception, on stairs that lead
  nowhere, on a floor that changes when it is loaded or is never finished, and if the way down stops having 51 floors.
- **NewRunTest** checks that nothing of one run reaches the next. It finds every static field of `fork/` that the game
  writes while playing, gives it a value no run would leave, then starts a new run and continues a saved one: a field
  that still holds that value was not put back (the New Stem's counter and the unique weapons' power once carried
  over). A new static field fails it until it is put back in `ForkHooks.resetRun`/`resetQuests`, kept in the save, or
  named in `OUTLIVE` with the reason it belongs to the app and not to a run.
- **StraysTest** checks who comes down the stairs with the hero, and that the rivals piled up in older saves go away.
- **SeasonsTest** checks the dates of the holidays of `fork/seasons`, and that each leaves its things on new floors, within reach.
- **WorkshopTest** checks that every run of Santa's workshop has its six elves, Grumblers, letters, belts and upgrades within reach,
  and when each hero look opens.
- **IceTest** checks that the hero can pick up an item on ice from anywhere around it, stops on items and stairs, and still slides otherwise.
- **UndergroundTest** checks that the underground look never closes a way, and that its switch turns it off.
- **TutorialTest** checks that no enemy of the tutorial is cunning or calls for help (and that one still does in a real run),
  and that the key's room marks where a search finds its hidden door. The statue's and key's rooms are played with real
  taps by the bot (`tools/bot`, `mode=tutorial`).
- **TransmutationWellTest** checks what the well of transmutation gives back: gems, potions and scrolls better, never worse.
- **ItemsTest** (artifact levels, bag sizes, the hollow rose), **ItemLinksTest** (items that join), **SkillsTest** and
  **TrinketSkillsTest** (what becomes an ability, also in older saves), **BossStrengthTest** (bosses that grow with
  their region) and **ExpeditionTest** (the surveyor's log) check one system each.
- **KillswitchTest** forces each way the game can get stuck on an actor thread like the game's: turns that never let
  time move on, an overflow, one turn that never ends, a frame that never ends (and one in the background, which must not
  count) and a sprite that never arrives, and a turn that nothing ends. Each must be stopped (the last two only put right), reported once, and leave the
  last normal save untouched with the moment it stopped beside it, which can be put back. It also checks that every
  crash, error message, caught error and stop becomes a report, that a death's run log says how the run ended.
- **LocksTest** checks that an enemy marking cells never holds what the screen needs to draw older marks, and that
  adding or removing a creature never holds the list of actors while it waits for that creature, nor the creature while its buffs go: enemies and
  screen run in two threads, and waiting for each other freezes the game with no error. Rule: a group of the screen
  is taken before any list of ours, never after. The bot finds new ones with `locks=1`.
- **BagsTest** hands out random items and bags with a full backpack: nothing is lost or doubled, and it always ends.
- **RushTest** checks that what the boss rush's bosses put on the floor (banner, crystals, portal, jar) is in the arena
  and not in the camp, also in fights already saved, and that a run lost to that bug goes back to its fight.
- **TextsTest** reads the compiled game for the text keys the code asks for, asks every item, creature, trap,
  plant and visible buff for its name and description, and compares `custom.properties` with
  `custom_es.properties` (same keys, same `%s` and `%d`). Keys built while playing can only be seen if they
  follow a list that `textsOfLists` goes through: heroes, subclasses, talents, feature switches, option profiles, interface styles
  and menu backgrounds. A thing that can't give its name or description on its own fails, unless it is one of the
  few in `NEED_OWNER` (buffs that only exist on someone): a description that crashes is what closed the journal twice.

## Every fix comes with its check

A fix whose test stays on someone's computer protects nothing: the next change can bring the bug back and nobody
notices. Up to v2.7 about 30 bugs reached players and only 3 of their fixes left a check here, although many were
tested with checks that were never committed. So:

- **A pull request that fixes a bug adds a check to `tools/checks` that fails without the fix and passes with it**,
  or says in its description why the bug can't be checked without a screen (then it names how it was tested).
- A check written to find or reproduce the bug is committed, not thrown away.
- A new system gets at least one check of what the player relies on: that it saves and loads, and that it works in a
  run begun before it existed.

The same code always gives the same result: seeds are fixed (`Random.fixed`), and there are no holidays. The
"sum of the floors" in the output is the same in every pass. If it ever isn't, find what is random before
trusting the check. To look for rare faults with other seeds:

```
./gradlew -p tools/checks test --tests '*FloorsTest*' -Pruns=100 -Pseed=5000
```

When a check fails: a missing text is fixed in the `.properties` files. `KNOWN` and `SHELLS` in TextsTest are only
for classes whose text the player can never see. A new way down or a new number of floors has to be told to
FloorsTest.
