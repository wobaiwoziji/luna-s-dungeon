package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.items.TomeOfMastery;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.sprites.ItemSprite;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 专精二选一窗口（精通卷轴使用）。
 * 2026-12-29：宽度按屏幕夹取；两个专精说明较长时正文切换为可滚动区域，三个按钮固定在底部。
 */
public class WndChooseWay extends Window {

	private static final int WIDTH		= 120;
	private static final int BTN_HEIGHT	= 18;
	private static final float GAP		= 2;

	public WndChooseWay( final TomeOfMastery tome, final HeroSubClass way1, final HeroSubClass way2 ) {

		super();

		int width = WindowFit.width( WIDTH );

		IconTitle titlebar = new IconTitle();
		titlebar.icon( new ItemSprite( tome.image(), null ) );
		titlebar.label( tome.name() );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		RenderedTextBlock hl = PixelScene.renderTextBlock( 6 );
		hl.text( way1.desc() + "\n\n" + way2.desc() + "\n\n" + Messages.get(this, "message"), width );

		float textTop = titlebar.bottom() + GAP;
		float buttonsH = 3 * BTN_HEIGHT + 2 * GAP;
		float maxH = WindowFit.maxHeight();
		float textBottom;
		ScrollPane pendingScroll = null;
		float pendingScrollY = 0f, pendingScrollH = 0f;

		if (textTop + hl.height() + GAP + buttonsH <= maxH) {
			hl.setPos( titlebar.left(), textTop );
			add( hl );
			textBottom = hl.bottom();
		} else {
			float paneH = Math.max( 30f, maxH - textTop - GAP - buttonsH );
			Component content = new Component();
			hl.setPos( 0, 0 );
			content.add( hl );
			content.setSize( width, hl.height() );

			ScrollPane pane = new ScrollPane( content );
			add( pane );
			pendingScroll = pane;
			pendingScrollY = textTop; pendingScrollH = paneH;
			textBottom = textTop + paneH;
		}

		RedButton btnWay1 = new RedButton( way1.title().toUpperCase() ) {
			@Override
			protected void onClick() {
				hide();
				tome.choose( way1 );
			}
		};
		btnWay1.setRect( 0, textBottom + GAP, width, BTN_HEIGHT );
		add( btnWay1 );

		RedButton btnWay2 = new RedButton( way2.title().toUpperCase() ) {
			@Override
			protected void onClick() {
				hide();
				tome.choose( way2 );
			}
		};
		btnWay2.setRect( 0, btnWay1.bottom() + GAP, btnWay1.width(), BTN_HEIGHT );
		add( btnWay2 );

		RedButton btnCancel = new RedButton( Messages.get(this, "cancel") ) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnCancel.setRect( 0, btnWay2.bottom() + GAP, width, BTN_HEIGHT );
		add( btnCancel );

		resize( width, (int) Math.ceil( btnCancel.bottom() ) );
		if (pendingScroll != null) {
			pendingScroll.setRect( 0, pendingScrollY, width, pendingScrollH );
		}
	}
}
