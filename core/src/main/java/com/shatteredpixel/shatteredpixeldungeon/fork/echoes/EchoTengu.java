package com.shatteredpixel.shatteredpixeldungeon.fork.echoes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.fork.rush.RushLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * The old Tengu: throws shurikens from range and, every time it takes a solid hit,
 * vanishes in smoke and reappears somewhere else in the arena. Below half health its
 * shurikens are poisoned.
 */
public class EchoTengu extends EchoBoss {

	{
		spriteClass = TenguSprite.class;
		HP = HT = 140;
		defenseSkill = 15;
		EXP = 20;
	}

	private int hurtSinceJump = 0;

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(6, 14);
	}

	@Override
	public int attackSkill( Char target ) {
		return 18;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		return new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos
				&& Dungeon.level.distance(pos, enemy.pos) <= 5;
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc(enemy, damage);
		if (HP*2 <= HT && Random.Int(2) == 0){
			Buff.affect(enemy, Poison.class).set(3 + Dungeon.scalingDepth()/3f);
		}
		return damage;
	}

	@Override
	public void damage( int dmg, Object src ) {
		int before = HP;
		super.damage(dmg, src);
		hurtSinceJump += before - HP;
		if (isAlive() && hurtSinceJump >= 18){
			hurtSinceJump = 0;
			jump();
		}
	}

	private void jump(){
		for (int tries = 0; tries < 50; tries++){
			int cell = Random.Int(Dungeon.level.length());
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) continue;
			if (Dungeon.level.distance(cell, Dungeon.hero.pos) < 4) continue;
			if (RushLevel.inCamp(Dungeon.level, cell)) continue;
			CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
			move(cell, false);
			if (sprite != null) sprite.place(cell);
			CellEmitter.get(cell).burst(Speck.factory(Speck.WOOL), 6);
			if (Random.Int(2) == 0) yell(Messages.get(this, "jump"));
			return;
		}
	}

	private static final String HURT = "hurt";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(HURT, hurtSinceJump);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		hurtSinceJump = bundle.getInt(HURT);
	}
}
