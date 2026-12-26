# Balance

## How a change is decided

The way Shattered does it: look at data, listen to players, change a few numbers at a time, look again.

1. **Measure.** What a common fight costs, in % of the hero's health, on every floor. Player run logs show the rest: gems,
   allies, potions and what people really die of.
2. **Compare** with SPD's own 26 floors, which are the reference.
3. **Change** the smallest number that explains the difference, and measure again.

## Measured 2026-12-23

A melee hero with SPD's usual gear for the floor and every upgrade found so far, against each enemy the game places.
No gems, allies, talents, potions, spells or bosses, so real runs are easier than this.

| Floors | Before | After | SPD, same depth |
|---|---|---|---|
| 1-5 | 17% | 16% | 17% |
| 6-10 | 16% | 11% | 8.5% |
| 11-15 | 0.4% | 6.8% | 8.5% |
| 16-20 | 1.8% | 6.3% | 9.2% |
| 21-25 | 0.8% | 7.4% | 9.2% |
| 26-30 | 1.6% | 6.4% | 13% |
| 31-35 | 1.0% | 8.2% | 13% |
| 36-40 | 0.7% | 8.8% | 16% |
| 41-45 | 1.1% | 9.7% | 16% |
| 46-50 | 2.6% | 10% | none |

The cause: each extra region gives 3 upgrade scrolls, 2 strength potions and its experience, but shares its depth with the
SPD region after it. On floor 21 the hero had 12 upgrades against enemies SPD expects you to meet with 6.

## Bosses, measured 2026-12-25

Whole fights played turn by turn on the boss's own floor, 30 of each, with the same hero. They come from a simulation, not
from players: the hero only walks up and hits, never dodges, heals or uses an item, and never dies. So the numbers are much
higher than in a real fight and only serve to compare. Median of the health lost, in % of the hero's:

| Floor | Boss | Bonus | Before | After | SPD hero, same depth |
|---|---|---|---|---|---|
| 5 | Goo | none | 118% | 118% | 113% |
| 10 | Spider Queen | none | 205% | 205% | 113% (Tengu) |
| 15 | Tengu | 35% | 58% | 109% | 113% |
| 20 | Primal Golem | 25% | 67% | 173% | 262% (DM-300) |
| 25 | DM-300 | 30% | 144% | 270% | 262% |
| 30 | Ice Guardian | 40% | 10% | 143% | 3383% (King) |
| 35 | King of Dwarves | 40% | 1135% | 1144% | 3383% |
| 40 | Lich | 30% | 67% | 143% | 1474% (Yog) |
| 45 | Yog-Dzewa | 50% | 511% | 931% | 1474% |
| 50 | Yog's Heart | 10% | 175% | 252% | 1474% (Yog) |

("Before" is from 12 fights each, except floors 5 and 10, which did not change.)

- SPD's last bosses cost this hero so much because the hero ignores their arenas and their helpers. That is why the new
  regions' bosses, which have neither, aim at more than one full health bar instead of at SPD's number.
- The King hardly moved: nearly all his damage comes from his court, which RegionStrength already made stronger. His bonus
  shows in his health.
- The rivals and the old bosses of the Chronicler's mirrors share the bonus of their floor. Before and after: Diamond Knight
  29% and 133%, Dwarf General 27% and 113%, Cerberus 18% and 171%. The Yog of old was not measured.
- Bosses' special attacks from SPD (bombs, gas, beams) keep their damage; their blows, health, accuracy, evasion and armour grow.
- To look at with real runs: the Spider Queen's poison piles up, and she costs twice what Tengu does in SPD at that depth.

## The run log

```
CPD-LOG 1 | version | CLASS/SUBCLASS | playing, won or killed by X | level, health, strength | upgrades | ...
gear: Longsword+7 [amethyst 2, ruby 1], ...
allies: Pet, ...
F21 (11/0) lv 18 hp 104 up 12 turns 1520 kills 14 (allies 3) low 62% | lost 88: Brute 40, ... | healed 90: rest 70, ...
```

`F21 (11/0)` is the floor shown and its depth and branch. `lv`, `hp` and `up` (upgrades used) are from the first arrival,
`low` is the lowest health. Healing named `other` came from something without its own line. `dev menu` means the developer
menu was on, so the run says nothing about balance; `log started late` means it began before the log existed.

Nothing personal goes in the log: no names, device, seed or dates. Keep it that way.

## Where sent logs arrive

A Firebase Realtime Database on the free plan. The game writes through its REST interface, so it needs no Firebase library
and no key. The rules (`tools/fork/runlog-rules/rules.json`) let anyone add a run and nobody read, change or delete one; the
owner reads them in the Firebase console, where the menu of the Data tab exports everything as JSON.

Nobody can tell a run sent by the game from one made up by a person, so the rules limit how much gets in. A run only goes in
together with a gate, `g0` to `g9`, that names it, and each gate lets one run in per hour. That makes 240 runs a day at most,
whoever sends them. With 15000 characters per run it would take about three months of nonstop abuse to fill the free 1 GB. A run
that finds its gates closed stays on the phone and is sent another time.

- What is left: someone could fill the gates with made-up runs, which delays the real ones and dirties the data. Look for
  many runs at an even pace before trusting a set, and delete them in the console.
- `GATES` and `MAX_LENGTH` in `RunLogSender` must match the rules.
- Since v2.7.15 a run's log also says how it ended, after the first line: `ended:` the floor, mode, turns on that floor,
  the bosses still standing with their health and the enemies the hero could not walk to; `errors:` how many errors the
  game caught during the run and the first kinds; `suspicious:` what looks like a bug (a boss never hurt after 100 turns
  on its floor, a boss or enemies out of reach, an error in the last 50 turns, an unknown killer); `last:` the last
  messages of the game log. Every death and victory is sent, if the player agreed (asked again in v2.7.15 for that).
- **Error reports** (`ErrorReports`: every Killswitch stop, crash screen, error message (`WndError`) and error the game
  caught (one per kind and session), sent only if the player agrees) use the
  same database with their own node and gates: `reports/` with `r0` to `r4`, one report per gate per hour, up to 8000
  characters, starting with `CPD-ERR 1 | v`. That is 120 a day at most, about 1 MB, so they can't fill the free plan
  either. `GATES` and `MAX_LENGTH` in `ErrorReports` must match the rules. Each report starts with the version and what
  stopped (`ENDLESS_TURNS`, `OVERFLOW`, `STUCK_TURN`, `STUCK_SCREEN`, `STUCK_SPRITE`, `LOST_TURN`, or `CRASH`, `SHOWN`, `CAUGHT`), then where in the code, then the
  run's data, like "Report a bug".
- Changing the rules: they are published by hand in the console. `try.sh`, next to them, tries them first with Firebase's
  emulator.
- Why not App Check (looked up 2026-12-23): it is free and can work outside Google Play, but it has no provider for desktop,
  leaves out phones without Google services, and needs Google's libraries in the game. Why not a Cloud Function: it needs
  the plan with a card.
