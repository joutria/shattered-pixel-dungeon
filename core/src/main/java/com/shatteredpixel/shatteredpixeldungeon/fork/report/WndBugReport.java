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

package com.shatteredpixel.shatteredpixeldungeon.fork.report;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

/**
 * Shows a bug report exactly as it will be written, then opens it as a new GitHub issue
 * in the browser or copies it, for players without a GitHub account.
 */
public class WndBugReport extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 200;
	private static final int BTN_HEIGHT = 18;
	private static final int GAP = 2;

	private final String data;
	private final String crash;
	private CheckBox includeCrash;
	private RenderedTextBlock preview;
	private ScrollPane pane;

	public WndBugReport(){
		super();

		final int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		data = BugReport.data(Game.scene() instanceof GameScene);
		crash = BugReport.lastCrash();

		IconTitle title = new IconTitle(Icons.get(Icons.WARNING), Messages.get(this, "title"));
		title.setRect(0, 0, width, 0);
		add(title);

		RenderedTextBlock info = PixelScene.renderTextBlock(Messages.get(this, "info"), 6);
		info.maxWidth(width);
		info.setPos(0, title.bottom() + GAP);
		add(info);
		float top = info.bottom() + 2*GAP;

		if (crash != null){
			includeCrash = new CheckBox(Messages.get(this, "crash", crash.split("\n", 2)[0])){
				@Override
				protected void onClick() {
					super.onClick();
					showReport();
				}
			};
			includeCrash.checked(true);
			includeCrash.setRect(0, top, width, BTN_HEIGHT);
			add(includeCrash);
			top = includeCrash.bottom() + GAP;
		}

		if (ErrorReports.available()){
			CheckBox sendErrors = new CheckBox(Messages.get(this, "send_errors")){
				@Override
				protected void onClick() {
					super.onClick();
					ErrorReports.allow(checked());
				}
			};
			sendErrors.checked(ErrorReports.allowed());
			sendErrors.setRect(0, top, width, BTN_HEIGHT);
			add(sendErrors);
			top = sendErrors.bottom() + GAP;
		}

		Component content = new Component();
		preview = PixelScene.renderTextBlock(6);
		preview.setHightlighting(false);
		preview.hardlight(0xAAAAAA);
		preview.maxWidth(width - 4);
		content.add(preview);
		pane = new ScrollPane(content);
		add(pane);
		preview.text(report());

		//the report scrolls, so the buttons are always on screen
		float room = PixelScene.uiCamera.height - 30 - top - BTN_HEIGHT - GAP;
		float paneHeight = Math.max(30, Math.min(room, crash != null ? 110 : preview.height() + 2));

		RedButton open = new RedButton(Messages.get(this, "open")){
			@Override
			protected void onClick() {
				String url = crashIncluded()
						? BugReport.crashUrl(report())
						: BugReport.url(Messages.get(WndBugReport.class, "issue_title"), report());
				if (ShatteredPixelDungeon.platform.openURI(url)){
					if (crashIncluded()) BugReport.forgetCrash();
					hide();
				} else {
					Gdx.app.getClipboard().setContents(report());
					ShatteredPixelDungeon.scene().addToFront(new WndMessage(Messages.get(WndBugReport.class, "no_browser")));
				}
			}
		};
		RedButton copy = new RedButton(Messages.get(this, "copy")){
			@Override
			protected void onClick() {
				Gdx.app.getClipboard().setContents(report());
				text(Messages.get(WndBugReport.class, "copied"));
			}
		};
		float openWidth = Math.round(width * 0.6f);
		open.setRect(0, top + paneHeight + GAP, openWidth, BTN_HEIGHT);
		copy.setRect(openWidth + GAP, open.top(), width - openWidth - GAP, BTN_HEIGHT);
		add(open);
		add(copy);

		resize(width, (int)Math.ceil(open.bottom()));
		pane.setRect(0, top, width, paneHeight);
		showReport();
	}

	private boolean crashIncluded(){
		return includeCrash != null && includeCrash.checked();
	}

	//a crash goes first: it carries its own copy of the run's data, from the moment it happened
	private String report(){
		if (!crashIncluded()) return data;
		String[] parts = crash.split("\n", 2);
		return parts[parts.length - 1] + "\n\n--- " + parts[0] + " / now ---\n" + data;
	}

	private void showReport(){
		preview.text(report());
		preview.setPos(0, 0);
		pane.content().setSize(pane.width(), preview.bottom() + 2);
		pane.scrollTo(0, 0);
	}

	//the button that opens this window from the in-game menu
	public static RedButton button( final Window menu ){
		RedButton btn = new RedButton(Messages.get(WndBugReport.class, "button")){
			@Override
			protected void onClick() {
				menu.hide();
				GameScene.show(new WndBugReport());
			}
		};
		btn.icon(Icons.get(Icons.NEWS));
		return btn;
	}
}
