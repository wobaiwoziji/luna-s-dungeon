package studio.baka.satoripixeldungeon.windows;

import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.SparseArray;
import studio.baka.satoripixeldungeon.Chrome;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 章节过场文本窗。
 * 2026-12-29：宽度按屏幕夹取；文本超过可用高度（最多 180，且不超过屏幕高）时切换为可滑动 ScrollPane，
 * 单击仍关闭（滚动区由 ScrollPane 处理拖拽/点击）。
 */
public class WndStory extends Window {

	private static final int WIDTH_P = 125;
	private static final int WIDTH_L = 160;
	private static final int MARGIN = 2;

	private static final float bgR	= 0.77f;
	private static final float bgG	= 0.73f;
	private static final float bgB	= 0.62f;

	public static final int ID_SEWERS		= 0;
	public static final int ID_PRISON		= 1;
	public static final int ID_CAVES		= 2;
	public static final int ID_CITY     	= 3;
	public static final int ID_HALLS		= 4;
	public static final int ID_LAST			= 5;
	public static final int ID_HALLOW		= 6;

	private static final SparseArray<String> CHAPTERS = new SparseArray<>();

	static {
		CHAPTERS.put( ID_SEWERS, "sewers" );
		CHAPTERS.put( ID_PRISON, "prison" );
		CHAPTERS.put( ID_CAVES, "caves" );
		CHAPTERS.put( ID_CITY, "city" );
		CHAPTERS.put( ID_HALLS, "halls" );
		CHAPTERS.put( ID_LAST, "last" );
		CHAPTERS.put( ID_HALLOW, "hallow" );
	}

	private final RenderedTextBlock tf;

	private float delay;

	public WndStory( String text ) {
		super( 0, 0, Chrome.get( Chrome.Type.SCROLL ) );

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );

		tf = PixelScene.renderTextBlock( text, 6 );
		tf.maxWidth( width - MARGIN * 2 );
		tf.invert();

		add( new PointerArea( chrome ) {
			@Override
			protected void onClick( PointerEvent event ) {
				hide();
			}
		} );

		float maxH = Math.min( 180f, WindowFit.maxHeight() - 4f );
		float textTop = 2f;

		if (textTop + tf.height() <= maxH) {
			tf.setPos(MARGIN, textTop);
			add( tf );
			resize( (int)(tf.width() + MARGIN * 2), (int)Math.ceil( tf.height() + 4 ) );
			return;
		}

		float paneH = Math.max( 40f, maxH - textTop );
		Component content = new Component();
		tf.setPos(0, 0);
		content.add( tf );
		content.setSize( width - MARGIN * 2, tf.height() );
		ScrollPane pane = new ScrollPane( content ) {
			@Override
			public void onClick( float x, float y ) {
				hide();
			}
		};
		add( pane );
		// 2026-12-29：先 resize 更新窗口相机，再 setRect ScrollPane
		resize( width, (int) Math.ceil( paneH + textTop + 2 ) );
		pane.setRect( MARGIN, textTop, width - MARGIN * 2, paneH );
	}

	@Override
	public void update() {
		super.update();

		if (delay > 0 && (delay -= Game.elapsed) <= 0) {
			shadow.visible = chrome.visible = tf.visible = true;
		}
	}

	public static void showChapter( int id ) {

		if (Dungeon.chapters.contains( id )) {
			return;
		}

		String text = Messages.get(WndStory.class, CHAPTERS.get( id ));
		if (text != null) {
			WndStory wnd = new WndStory( text );
			wnd.delay = 0.6f;
			wnd.shadow.visible = wnd.chrome.visible = wnd.tf.visible = false;

			Game.scene().add( wnd );

			Dungeon.chapters.add( id );
		}
	}
}
