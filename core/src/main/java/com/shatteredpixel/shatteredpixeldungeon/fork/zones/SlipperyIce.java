package com.shatteredpixel.shatteredpixeldungeon.fork.zones;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Slippery ice for the Cold Vaults: step on it and you keep sliding the way you were going
 * until something stops you. Fire melts it into water. Placed ice lasts for good (value 2);
 * ice the cold monsters spread melts after a while (value counts down from 30).
 */
public class SlipperyIce extends Blob {

	public static final int PERMANENT = 1000;

	//last position of each char, to know who just moved onto the ice and which way. Not saved.
	private final HashMap<Integer, Integer> lastPos = new HashMap<>();
	//where the hero slid to on the way to one same destination. Not saved.
	private final HashSet<Integer> landings = new HashSet<>();
	private HeroAction walk = null;

	//the ice took the hero back to where it had already left them: without this they would walk in circles for ever
	private void slid( Hero hero, int cell ){
		hero.forgetPath();
		if (hero.curAction != walk) landings.clear();
		walk = hero.curAction;
		if (walk == null || landings.add(cell)) return;
		landings.clear();
		hero.interrupt();
		GLog.w(Messages.get(this, "circles"));
	}

	//steps from each cell to the item the hero is going for, or null
	private int[] toItem = null;

	private void aim( Hero hero ){
		toItem = null;
		if (!(hero.curAction instanceof HeroAction.PickUp)) return;
		PathFinder.buildDistanceMap(hero.curAction.dst, Dungeon.level.passable);
		toItem = PathFinder.distance.clone();
	}

	//going for an item, the hero doesn't let the ice carry them away from it
	private boolean away( int from, int to ){
		return toItem != null && toItem[to] >= toItem[from];
	}

	//the hero can stop where there is something to pick up or a way out of the floor, or they could never use them
	private static boolean holdsHero( int cell ){
		return Dungeon.level.heaps.get(cell) != null || Dungeon.level.getTransition(cell) != null;
	}

	@Override
	protected void evolve() {
		Level level = Dungeon.level;
		Blob fire = level.blobs.get(Fire.class);
		int cell;
		for (int i = area.left-1; i <= area.right; i++) {
			for (int j = area.top-1; j <= area.bottom; j++) {
				cell = i + j * level.width();
				if (!level.insideMap(cell)) continue;
				if (cur[cell] <= 0){
					off[cell] = 0;
					continue;
				}
				if (com.shatteredpixel.shatteredpixeldungeon.fork.elements.ForkBlobs.at(fire, cell) > 0 || level.solid[cell] || level.pit[cell]){
					//melts into a puddle
					off[cell] = 0;
					if (com.shatteredpixel.shatteredpixeldungeon.fork.elements.ForkBlobs.at(fire, cell) > 0 && level.map[cell] == Terrain.EMPTY){
						Level.set(cell, Terrain.WATER, level);
						GameScene.updateMap(cell);
					}
					continue;
				}
				off[cell] = cur[cell] >= PERMANENT ? cur[cell] : cur[cell] - 1;
				volume += off[cell];
			}
		}

		HashMap<Integer, Integer> seen = new HashMap<>();
		for (Char ch : Actor.chars().toArray(new Char[0])){
			seen.put(ch.id(), ch.pos);
			if (ch.pos < 0 || off[ch.pos] <= 0 || ch.flying || ch.isImmune(Frost.class) || com.shatteredpixel.shatteredpixeldungeon.fork.elements.GlyphTerrain.sureFooted(ch) || !ch.isAlive()) continue;
			if (Char.hasProp(ch, Char.Property.IMMOVABLE) || Char.hasProp(ch, Char.Property.LARGE)) continue;
			Integer prev = lastPos.get(ch.id());
			if (prev == null || prev == ch.pos || !level.adjacent(prev, ch.pos)) continue;
			int dir = ch.pos - prev;
			int dist = 0;
			int c = ch.pos;
			//slide until the ice ends or something is in the way (at most 4 tiles)
			if (ch == Dungeon.hero) aim(Dungeon.hero);
			while (dist < 4 && !(ch == Dungeon.hero && holdsHero(c))){
				int next = c + dir;
				if (!level.insideMap(next) || level.solid[next] || Actor.findChar(next) != null) break;
				if (ch == Dungeon.hero && away(c, next)) break;
				c = next;
				dist++;
				if (off[c] <= 0) break;
			}
			if (dist > 0){
				if (ch.sprite != null && level.heroFOV[ch.pos]){
					ch.sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "slide"));
				}
				WandOfBlastWave.throwChar(ch, new Ballistica(ch.pos, c, Ballistica.MAGIC_BOLT), dist, false, false, this);
				seen.put(ch.id(), c);
				if (ch == Dungeon.hero) slid(Dungeon.hero, c);
			}
		}
		lastPos.clear();
		lastPos.putAll(seen);
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use(emitter);
		emitter.pour(com.shatteredpixel.shatteredpixeldungeon.fork.elements.PuddleParticle.ICE_FACTORY,
				com.shatteredpixel.shatteredpixeldungeon.fork.elements.PuddleParticle.POUR);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}

	//covers a cell with ice that melts after a while
	public static void freeze( int cell ){
		Level level = Dungeon.level;
		if (level.solid[cell] || level.pit[cell]) return;
		SlipperyIce ice = (SlipperyIce) level.blobs.get(SlipperyIce.class);
		if (com.shatteredpixel.shatteredpixeldungeon.fork.elements.ForkBlobs.at(ice, cell) >= PERMANENT) return;
		GameScene.add(Blob.seed(cell, 30, SlipperyIce.class));
	}
}
