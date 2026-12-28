package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.items.Heap;
import studio.baka.satoripixeldungeon.items.Item;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.ItemSlot;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 地面物品/堆叠信息窗。
 * 2026-12-29：宽度按屏幕夹取；意识/装备长描述超过屏幕高度时，正文切换为可滚动区域
 * （标题栏固定；意识卡片查看大图的点击区保留）。
 */
public class WndInfoItem extends Window {

	private static final float GAP	= 2;

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 144;

	public WndInfoItem( Heap heap ) {

		super();

		if (heap.type == Heap.Type.HEAP || heap.type == Heap.Type.FOR_SALE) {
			fillFields( heap.peek() );

		} else {
			fillFields( heap );

		}
	}

	public WndInfoItem( Item item ) {
		super();

		fillFields( item );
	}

	private void fillFields( Heap heap ) {

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );

		IconTitle titlebar = new IconTitle( heap );
		titlebar.color( TITLE_COLOR );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( heap.info(), 6 );
		txtInfo.maxWidth(width);
		addInfo( titlebar, txtInfo, width, null );
	}

	private void fillFields( Item item ) {

		int color = TITLE_COLOR;
		if (item.levelKnown && item.level() > 0) {
			color = ItemSlot.UPGRADED;
		} else if (item.levelKnown && item.level() < 0) {
			color = ItemSlot.DEGRADED;
		}

		int width = WindowFit.width( SPDSettings.landscape() ? WIDTH_L : WIDTH_P );

		IconTitle titlebar = new IconTitle( item );
		titlebar.color( color );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( item.info(), 6 );
		txtInfo.maxWidth(width);
		final Memory memory = (item instanceof Memory && ((Memory) item).artAsset() != null) ? (Memory) item : null;
		addInfo( titlebar, txtInfo, width, memory );
	}

	/** 添加正文：能放下就直接放；放不下则包进 ScrollPane 并返回实际底部坐标。 */
	private float addInfo( IconTitle titlebar, RenderedTextBlock txtInfo, int width, final Memory memory ) {

		float top = titlebar.bottom() + GAP;
		float maxH = WindowFit.maxHeight();

		if (top + txtInfo.height() <= maxH) {
			txtInfo.setPos( 0, top );
			add( txtInfo );
			float bottom = top + txtInfo.height();
			addArtHot( 0, 0, width, bottom, memory );
			resize( width, (int)Math.ceil( bottom ) );
			return bottom;
		}

		float paneH = Math.max( 30f, maxH - top );
		Component content = new Component();
		txtInfo.setPos( 0, 0 );
		content.add( txtInfo );
		content.setSize( width, txtInfo.height() );

		ScrollPane pane = new ScrollPane( content ) {
			@Override
			public void onClick( float x, float y ) {
				if (memory != null) Game.scene().addToFront( new WndMemoryArt( memory ) );
			}
		};
		add( pane );
		// 2026-12-29：先 resize 更新窗口相机，再 setRect ScrollPane
		resize( width, (int)Math.ceil( top + paneH ) );
		pane.setRect( 0, top, width, paneH );
		return top + paneH;
	}

	/** 2026-12-28：意识卡片单击上方信息区打开高清大图（与 WndItem 一致）。 */
	private void addArtHot( float x, float y, float width, float height, final Memory memory ) {
		if (memory == null) return;
		Button artHot = new Button() {
			@Override
			protected void onClick() {
				Game.scene().addToFront(new WndMemoryArt(memory));
			}
		};
		artHot.setRect( x, y, width, height );
		add( artHot );
	}
}
