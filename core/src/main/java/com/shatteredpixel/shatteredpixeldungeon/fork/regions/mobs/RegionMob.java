package com.shatteredpixel.shatteredpixeldungeon.fork.regions.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.fork.mobs.Caster;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/**
 * Base for the new regions' enemies: plain stats in fields, an optional spell
 * (zapRange > 0, see Caster), and helpers for the usual tricks (exploding, summoning,
 * standing still). Sprites come from Remixed Dungeon (GPL-3.0, NYRDS) via RegionSprite.
 */
public abstract class RegionMob extends Caster {

	protected int dmgMin = 1, dmgMax = 4;
	protected int acc = 10;
	protected int armor = 0;
	//turrets, eggs and the like never walk
	protected boolean stationary = false;

	{
		zapRange = 0;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(dmgMin, dmgMax);
	}

	//spells hit harder along with everything else (SPD does the same with its casters)
	protected int zapDamage( int min, int max ){
		return Math.round(Random.NormalIntRange(min, max)
				* com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge.statModifier(this));
	}

	@Override
	public int attackSkill( Char target ) {
		return acc;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, armor);
	}

	@Override
	protected boolean canZap( Char enemy ) {
		return zapRange > 0 && super.canZap(enemy);
	}

	@Override
	protected void onZap( Char enemy ) {
	}

	@Override
	protected boolean getCloser( int target ) {
		if (stationary) return false;
		return super.getCloser(target);
	}

	@Override
	protected boolean getFurther( int target ) {
		if (stationary) return false;
		return super.getFurther(target);
	}

	//hits everything around the cell for the given damage, with a blast
	protected void explode( int cell, int min, int max ){
		if (Dungeon.level.heroFOV[cell]){
			CellEmitter.center(cell).burst(BlastParticle.FACTORY, 20);
			CellEmitter.get(cell).burst(SmokeParticle.FACTORY, 6);
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
		}
		for (int i : PathFinder.NEIGHBOURS9){
			Char ch = Actor.findChar(cell + i);
			if (ch != null && ch != this && ch.isAlive()){
				int dmg = Random.NormalIntRange(min, max) - ch.drRoll();
				if (dmg > 0) ch.damage(dmg, this);
				onBlastHit(ch);
				if (ch == Dungeon.hero && !ch.isAlive()){
					Dungeon.fail(this);
					GLog.n(Messages.get(this, "kill"));
				}
			}
		}
	}

	protected void onBlastHit( Char ch ){
	}

	//how many living enemies of a class share the floor
	protected static int count( Class<? extends Mob> cls ){
		int n = 0;
		for (Mob m : Dungeon.level.mobs){
			if (m.getClass() == cls && m.isAlive()) n++;
		}
		return n;
	}

	//calls up a helper next to the given cell, already hunting; null if there was no room
	protected Mob summon( Class<? extends Mob> cls, int near ){
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8){
			int c = near + i;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c] && Actor.findChar(c) == null){
				cells.add(c);
			}
		}
		if (cells.isEmpty()) return null;
		Mob m = Reflection.newInstance(cls);
		m.pos = Random.element(cells);
		m.state = m.HUNTING;
		GameScene.add(m, 1f);
		Dungeon.level.occupyCell(m);
		if (Dungeon.level.heroFOV[m.pos]){
			CellEmitter.get(m.pos).burst(SmokeParticle.FACTORY, 4);
		}
		return m;
	}

	//a random cell on the level the hero cannot see, for things that come out of the walls
	protected static int hiddenCell( Level level, Mob mob ){
		for (int tries = 0; tries < 50; tries++){
			int c = level.randomRespawnCell(mob);
			if (c >= 0 && !level.heroFOV[c] && Actor.findChar(c) == null) return c;
		}
		return -1;
	}
}
