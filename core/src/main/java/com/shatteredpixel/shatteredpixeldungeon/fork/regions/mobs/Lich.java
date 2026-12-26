package com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

/**
 * Boss of the Necropolis. Shadow bolts, a court of the dead it raises every few turns, and
 * a phylactery (the Jar of Souls) somewhere on the floor: while the jar stands, the Lich
 * comes back from death at full strength.
 */
public class Lich extends RegionBoss {

	{
		spriteClass = Sprite.class;
		HP = HT = 760;
		defenseSkill = 24;
		acc = 40;
		dmgMin = 18; dmgMax = 28;
		armor = 12;
		EXP = 100;
		zapRange = 6;
		zapCooldown = 3f;
		specialCooldown = 9f;
		properties.add(Property.UNDEAD);
	}

	//places the jar far from the stairs down, when the floor is made
	public static void placeJar( com.shatteredpixel.shatteredpixeldungeon.levels.Level level ){
		JarOfSouls jar = new JarOfSouls();
		int best = -1;
		for (int tries = 0; tries < 60; tries++){
			int c = level.randomRespawnCell(jar);
			if (c < 0 || level.findMob(c) != null) continue;
			if (!com.shatteredpixel.shatteredpixeldungeon.fork.quests.Placement.good(level, c)) continue;
			if (best == -1 || level.distance(c, level.exit()) > level.distance(best, level.exit())) best = c;
		}
		if (best < 0) return;
		jar.pos = best;
		level.mobs.add(jar);
	}

	private static Mob jar(){
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof JarOfSouls && m.isAlive()) return m;
		}
		return null;
	}

	@Override
	protected void onZap( Char enemy ) {
		int dmg = zapDamage(18, 28);
		enemy.damage(dmg, this);
		if (enemy.isAlive()) Buff.prolong(enemy, Weakness.class, 5f);
		if (enemy == Dungeon.hero && !enemy.isAlive()){
			Dungeon.fail(this);
			GLog.n(Messages.get(this, "kill"));
		}
	}

	@Override
	protected boolean special( Char enemy ) {
		if (count(Zombie.class) + count(DeathKnight.class) >= 3) return false;
		summon(Random.Int(2) == 0 ? Zombie.class : DeathKnight.class, pos);
		yell(Messages.get(this, "raise"));
		spend(TICK);
		return true;
	}

	@Override
	public void die( Object cause ) {
		if (jar() != null){
			HP = HT;
			yell(Messages.get(this, "undying"));
			if (Dungeon.level.heroFOV[pos]) CellEmitter.get(pos).burst(ShadowParticle.UP, 14);
			//it reforms somewhere else on the floor
			int c = hiddenCell(Dungeon.level, this);
			if (c >= 0 && Actor.findChar(c) == null){
				move(c, false);
				if (sprite != null) sprite.place(c);
			}
			return;
		}
		super.die(cause);
	}

	public static class Sprite extends RegionSprite {
		public Sprite(){
			super();
			boltType = MagicMissile.SHADOW;
			sheet("lich", 16, 16, f(0, 1, 0, 1, 2, 3, 4), 6, f(8, 9, 10, 11, 0), f(2, 3, 4), f(5, 6, 7), f(12, 13, 14, 15));
			scale.set(1.25f);
		}
	}
}
