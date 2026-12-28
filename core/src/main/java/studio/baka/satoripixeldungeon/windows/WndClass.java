package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Badges;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.WindowFit;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;

/**
 * 角色天赋/专精预览窗口。
 * 2026-12-29：宽度按屏幕夹取；专精说明过长时内容放进 ScrollPane 上下滑动，不再超出画面。
 */
public class WndClass extends WndTabbed {

	private static final int WIDTH			= 110;

	private static final int TAB_WIDTH	= 50;

	private final HeroClass cl;
	private final int pageWidth;

    public WndClass( HeroClass cl ) {

		super();

		this.cl = cl;
		pageWidth = WindowFit.width( WIDTH );

        PerksTab tabPerks = new PerksTab();
		add(tabPerks);

		Tab tab = new RankingTab( cl.title().toUpperCase(), tabPerks);
		tab.setSize( TAB_WIDTH, tabHeight() );
		add( tab );

		MasteryTab tabMastery = null;
		if (Badges.isUnlocked( cl.masteryBadge() )) {
            tabMastery = new MasteryTab();
			add(tabMastery);

			tab = new RankingTab( Messages.get(this, "mastery"), tabMastery);
			add( tab );

			resize(
					(int)Math.max( tabPerks.width, tabMastery.width ),
					(int)Math.max( tabPerks.height, tabMastery.height ) );
		} else {
			resize( (int) tabPerks.width, (int) tabPerks.height );
		}

		layoutTabs();
		// 2026-12-29：窗口 resize（相机已更新）后再布局 Tab 内的 ScrollPane，避免错位
		tabPerks.layoutPane();
		if (tabMastery != null) tabMastery.layoutPane();

		select( 0 );
	}

	private class RankingTab extends LabeledTab {

		private final Group page;

		public RankingTab( String label, Group page ) {
			super( label );
			this.page = page;
		}

		@Override
		protected void select( boolean value ) {
			super.select( value );
			if (page != null) {
				page.visible = page.active = selected;
			}
		}
	}

	private class PerksTab extends Group {

		private static final int MARGIN	= 4;
		private static final int GAP	= 4;

		public float height;
		public float width;
		private ScrollPane pane;
		private float paneW, paneH;

		void layoutPane() {
			if (pane != null) {
				// 2026-12-29：PerksTab 加入窗口后再 setRect，此时 camera() 才可用（修复 ScrollPane.layout NPE）
				pane.setRect(0, 0, paneW, paneH);
			}
		}

		public PerksTab() {
			super();

			float dotWidth = 0;
			String[] items = cl.perks();
			Component content = new Component();
			float pos = MARGIN;

			for (int i=0; i < items.length; i++) {

				if (i > 0) {
					pos += GAP;
				}

				RenderedTextBlock item = PixelScene.renderTextBlock( "-" + items[i], 6 );
				item.maxWidth((int)(pageWidth - MARGIN * 2 - dotWidth));
				item.setPos(MARGIN, pos);
				content.add( item );

				pos += item.height();
			}

			width = pageWidth;
			float fullH = pos + MARGIN;
			float maxH = Math.max(60f, WindowFit.maxHeight() - 34f);
			if (fullH <= maxH) {
				add( content );
				height = fullH;
			} else {
				content.setSize(pageWidth, pos);
				pane = new ScrollPane( content );
				add( pane );
				paneW = pageWidth;
				paneH = maxH;
				height = maxH;
			}
		}
	}

	private class MasteryTab extends Group {

		private static final int MARGIN	= 4;

		public float height;
		public float width;
		private ScrollPane pane;
		private float paneX, paneY, paneW, paneH;

		void layoutPane() {
			if (pane != null) {
				pane.setRect(paneX, paneY, paneW, paneH);
			}
		}

		public MasteryTab() {
			super();

			String message = null;
			switch (cl) {
				case WARRIOR:
					message = HeroSubClass.ULTIMATE.desc() + "\n\n" + HeroSubClass.CORE_PASSIVE.desc();
					break;
				case MAGE:
					message = HeroSubClass.BATTLEMAGE.desc() + "\n\n" + HeroSubClass.WARLOCK.desc();
					break;
				case ROGUE:
					message = HeroSubClass.FREERUNNER.desc() + "\n\n" + HeroSubClass.ASSASSIN.desc();
					break;
				case HUNTRESS:
					message = HeroSubClass.SNIPER.desc() + "\n\n" + HeroSubClass.WARDEN.desc();
					break;
			}

			RenderedTextBlock text = PixelScene.renderTextBlock( 6 );
			text.text( message, pageWidth - MARGIN * 2 );

			width = pageWidth;
			float fullH = text.height() + MARGIN * 2;
			float maxH = Math.max(60f, WindowFit.maxHeight() - 34f);
			if (fullH <= maxH) {
				text.setPos( MARGIN, MARGIN );
				add( text );
				height = fullH;
			} else {
				float scrollH = Math.max(30f, maxH - MARGIN * 2);
				Component content = new Component();
				text.setPos(0, 0);
				content.add( text );
				content.setSize(pageWidth - MARGIN * 2, text.height());
				pane = new ScrollPane( content );
				add( pane );
				paneX = MARGIN; paneY = MARGIN;
				paneW = pageWidth - MARGIN * 2; paneH = scrollH;
				height = scrollH + MARGIN * 2;
			}
		}
	}
}