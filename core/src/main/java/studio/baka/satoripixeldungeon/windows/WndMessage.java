package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 通用文本提示框（角色初始装备/技能/专精说明、解锁提示等）。
 * 2026-12-29：宽度按屏幕夹取；文本超过屏幕可用高度时自动切换为可上下滑动的 ScrollPane，
 * 避免选人界面里较长的专精说明/角色介绍超出画面。
 */
public class WndMessage extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 144;
	private static final int MARGIN = 4;

	public WndMessage( String text ) {

		super();

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );
		RenderedTextBlock info = PixelScene.renderTextBlock( text, 6 );
		info.maxWidth( Math.max( 40, width - MARGIN * 2 ) );

		float fullH = info.height() + MARGIN * 2;
		float maxH = WindowFit.maxHeight();

		if (fullH <= maxH) {
			info.setPos( MARGIN, MARGIN );
			add( info );
			resize( width, (int) Math.ceil( fullH ) );
			return;
		}

		float paneH = Math.max( 30f, maxH - MARGIN * 2 );
		Component content = new Component();
		info.setPos( 0, 0 );
		content.add( info );
		content.setSize( width - MARGIN * 2, info.height() );

		ScrollPane pane = new ScrollPane( content );
		add( pane ); // 先 add 才能拿到 Window 相机，再 setRect 触发布局（否则 ScrollPane.layout camera() NPE）
		pane.setRect( MARGIN, MARGIN, width - MARGIN * 2, paneH );

		resize( width, (int) Math.ceil( paneH + MARGIN * 2 ) );
	}
}
