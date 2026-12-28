package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 带标题栏的文本窗口（图标+标题+长说明，如教程/升级提示）。
 * 2026-12-29：宽度按屏幕夹取；正文超过屏幕可用高度时切成可滚动区域（标题保持固定）。
 */
public class WndTitledMessage extends Window {

	protected static final int WIDTH_P    = 120;
	protected static final int WIDTH_L    = 160;
	protected static final int GAP	= 2;

	public WndTitledMessage( Image icon, String title, String message ) {

		this( new IconTitle( icon, title ), message );

	}

	public WndTitledMessage( Component titlebar, String message ) {

		super();

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );

		titlebar.setRect( 0, 0, width, 0 );
		add(titlebar);

		RenderedTextBlock text = PixelScene.renderTextBlock( 6 );
		text.text( message, width );
		float textTop = titlebar.bottom() + 2*GAP;
		float maxH = WindowFit.maxHeight();

		if (textTop + text.height() + 2 <= maxH) {
			text.setPos( titlebar.left(), textTop );
			add( text );
			resize( width, (int)text.bottom() + 2 );
			return;
		}

		float paneH = Math.max( 30f, maxH - textTop - 2 );
		Component content = new Component();
		text.setPos( 0, 0 );
		content.add( text );
		content.setSize( width, text.height() );

		ScrollPane pane = new ScrollPane( content );
		add( pane );
		// 2026-12-29：先 resize 更新窗口相机，再 setRect ScrollPane
		resize( width, (int)(textTop + paneH + 2) );
		pane.setRect( titlebar.left(), textTop, width, paneH );
	}
}
