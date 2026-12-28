package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 通用选项确认框（标题 + 正文 + 若干按钮，如删除存档确认、重置确认等）。
 * 2026-12-29：宽度按屏幕夹取；正文过长时切换为可滚动区域，按钮固定在下方。
 */
public class WndOptions extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 144;

	private static final int MARGIN 		= 2;
	private static final int BUTTON_HEIGHT	= 20;

	public WndOptions( String title, String message, String... options ) {
		super();

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );

		RenderedTextBlock tfTitle = PixelScene.renderTextBlock( title, 9 );
		tfTitle.hardlight( TITLE_COLOR );
		tfTitle.setPos(MARGIN, MARGIN);
		tfTitle.maxWidth(width - MARGIN * 2);
		add( tfTitle );

		RenderedTextBlock tfMesage = PixelScene.renderTextBlock( 6 );
		tfMesage.text(message, width - MARGIN * 2);

		float msgTop = tfTitle.top() + tfTitle.height() + 2*MARGIN;
		float buttonsH = options.length * (BUTTON_HEIGHT + MARGIN);
		float maxH = WindowFit.maxHeight();
		float pos;
		ScrollPane pendingScroll = null;
		float pendingScrollH = 0f;

		if (msgTop + tfMesage.height() + 2*MARGIN + buttonsH <= maxH) {
			tfMesage.setPos( MARGIN, msgTop );
			add( tfMesage );
			pos = tfMesage.bottom() + 2*MARGIN;
		} else {
			float paneH = Math.max( 30f, maxH - msgTop - 2*MARGIN - buttonsH );
			Component content = new Component();
			tfMesage.setPos( 0, 0 );
			content.add( tfMesage );
			content.setSize( width - MARGIN * 2, tfMesage.height() );

			ScrollPane pane = new ScrollPane( content );
			add( pane );
			pendingScroll = pane;
			pendingScrollH = paneH;
			pos = msgTop + paneH + 2*MARGIN;
		}

		for (int i=0; i < options.length; i++) {
			final int index = i;
			RedButton btn = new RedButton( options[i] ) {
				@Override
				protected void onClick() {
					hide();
					onSelect( index );
				}
			};
			btn.setRect( MARGIN, pos, width - MARGIN * 2, BUTTON_HEIGHT );
			add( btn );

			pos += BUTTON_HEIGHT + MARGIN;
		}

		resize( width, (int)Math.ceil( pos ) );
		if (pendingScroll != null) {
			pendingScroll.setRect( MARGIN, msgTop, width - MARGIN * 2, pendingScrollH );
		}
	}

	protected void onSelect( int index ) {}
}
