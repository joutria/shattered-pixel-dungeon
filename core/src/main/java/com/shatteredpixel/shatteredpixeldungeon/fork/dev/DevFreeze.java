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


package com.shatteredpixel.shatteredpixeldungeon.fork.dev;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;

/**
 * Dev menu: breaks the turns on purpose, to see the Killswitch (fork/report) stop the game and keep the run on a phone.
 * The actors added here are never saved, so a run continued afterwards no longer has them.
 */
public enum DevFreeze {
	ENDLESS, OVERFLOW, TURN, SPRITE;

	public void run(){
		switch (this){
			case ENDLESS:
				Actor.add(new Breaker(){
					@Override
					protected boolean act(){
						return true; //acts again at once, without time moving on
					}
				});
				break;
			case OVERFLOW:
				Actor.add(new Breaker(){
					@Override
					protected boolean act(){
						return deeper(0) > 0;
					}
					private int deeper( int n ){
						return deeper(n + 1) + 1;
					}
				});
				break;
			case TURN:
				Actor.add(new Breaker(){
					@Override
					protected boolean act(){
						long n = 0;
						while (n >= 0) n = (n + 1) % 1_000_000; //one turn that never ends
						return true;
					}
				});
				break;
			case SPRITE:
				//the hero's sprite says it is still walking, so the next turn waits for it
				if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.isMoving = true;
				break;
		}
	}

	private static abstract class Breaker extends Actor {
		{
			actPriority = VFX_PRIO;
		}
	}
}
