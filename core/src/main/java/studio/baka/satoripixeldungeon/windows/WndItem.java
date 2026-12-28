package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.items.Item;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.ItemSlot;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

import java.util.ArrayList;
import java.util.Comparator;

/**
 * 物品操作窗（背包/地面物品：名称、说明、动作按钮；意识卡可点开高清大图）。
 * 2026-12-29：小屏适配——宽度夹在屏幕内，说明过长时正文进 ScrollPane 滚动（按钮固定底部）。
 */
public class WndItem extends Window {
	
	//only one wnditem can appear at a time
	private static WndItem INSTANCE;

	private static final float BUTTON_HEIGHT	= 16;
	
	private static final float GAP	= 2;
	
	private static final int WIDTH_MIN = 120;
	private static final int WIDTH_MAX = 220;

	public WndItem( final WndBag owner, final Item item ){
		this( owner, item, owner != null );
	}
	
	public WndItem( final WndBag owner, final Item item , final boolean options ) {
		
		super();
		
		if( INSTANCE != null ){
			INSTANCE.hide();
		}
		INSTANCE = this;

		// 2026-12-29：宽度/高度按屏幕夹取；长描述切换为 ScrollPane（按钮固定在滚动区下方，不随内容滚动）
		int maxWidth = Math.min( WIDTH_MAX, (int) Math.max( 80, WindowFit.maxWidth() ) );
		int width = Math.min( WIDTH_MIN, maxWidth );

		RenderedTextBlock info = PixelScene.renderTextBlock( item.info(), 6 );
		info.maxWidth(width);

		//info box can go out of the screen on landscape, so widen it
		while (SPDSettings.landscape()
				&& info.height() > 100
				&& width < maxWidth){
			width = Math.min( maxWidth, width + 20 );
			info.maxWidth(width);
		}

		IconTitle titlebar = new IconTitle( item );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		if (item.levelKnown && item.level() > 0) {
			titlebar.color( ItemSlot.UPGRADED );
		} else if (item.levelKnown && item.level() < 0) {
			titlebar.color( ItemSlot.DEGRADED );
		}

		// 先创建操作按钮（稍后统一排版）；先算按钮区高度，便于决定正文是否需要滚动
		ArrayList<RedButton> buttons = new ArrayList<>();
		if (Dungeon.hero.isAlive() && options) {
			for (final String action:item.actions( Dungeon.hero )) {

				RedButton btn = new RedButton( Messages.get(item, "ac_" + action), 8 ) {
					@Override
					protected void onClick() {
						hide();
						if (owner != null && owner.parent != null) owner.hide();
						if (Dungeon.hero.isAlive()) item.execute( Dungeon.hero, action );
					}
				};
				btn.setSize( btn.reqWidth(), BUTTON_HEIGHT );
				buttons.add(btn);
				add( btn );

				if (action.equals(item.defaultAction)) {
					btn.textColor( TITLE_COLOR );
				}

			}
		}

		float btnAreaH = buttons.isEmpty() ? 0f : layoutButtons( new ArrayList<>(buttons), width, 0f );
		float maxH = WindowFit.maxHeight();
		float infoTop = titlebar.bottom() + GAP;
		float infoH = info.height();
		float totalH = infoTop + infoH + (buttons.isEmpty() ? 0f : GAP + btnAreaH + GAP);

		final Memory memory = (item instanceof Memory && ((Memory) item).artAsset() != null) ? (Memory) item : null;
		float infoBottom;
		ScrollPane pendingScroll = null;
		float pendingScrollX = 0f, pendingScrollY = 0f, pendingScrollW = 0f, pendingScrollH = 0f;

		if (totalH <= maxH) {
			info.setPos( 0, infoTop );
			add( info );
			infoBottom = infoTop + infoH;

			// 用户 2026-12-28：意识卡片单击上方信息区（图标+标题+说明）打开高清大图查看窗。
			if (memory != null) {
				Button artHot = new Button() {
					@Override
					protected void onClick() {
						Game.scene().addToFront(new WndMemoryArt(memory));
					}
				};
				artHot.setRect(0, 0, width, infoBottom);
				add(artHot);
			}
		} else {
			float paneH = Math.max( 30f, maxH - infoTop - (buttons.isEmpty() ? 0f : GAP + btnAreaH + GAP) );
			Component content = new Component();
			info.setPos( 0, 0 );
			content.add( info );
			content.setSize( width, infoH );

			ScrollPane pane = new ScrollPane( content ) {
				@Override
				public void onClick( float x, float y ) {
					if (memory != null) Game.scene().addToFront( new WndMemoryArt( memory ) );
				}
			};
			add( pane );
			pendingScroll = pane;
			pendingScrollX = 0f; pendingScrollY = infoTop; pendingScrollW = width; pendingScrollH = paneH;
			infoBottom = infoTop + paneH;
		}

		float y = infoBottom + GAP;

		if (!buttons.isEmpty()) {
			y = layoutButtons( buttons, width, y );
		}

		resize( width, (int) Math.ceil( y ) );
		// 2026-12-29：窗口 resize 更新相机后再布局 ScrollPane，避免内容错位
		if (pendingScroll != null) {
			pendingScroll.setRect( pendingScrollX, pendingScrollY, pendingScrollW, pendingScrollH );
		}
	}

	private static float layoutButtons(ArrayList<RedButton> buttons, float width, float y){
		ArrayList<RedButton> curRow = new ArrayList<>();
		float widthLeftThisRow = width;
		
		while( !buttons.isEmpty() ){
			RedButton btn = buttons.get(0);
			
			widthLeftThisRow -= btn.width();
			if (curRow.isEmpty()) {
				curRow.add(btn);
				buttons.remove(btn);
			} else {
				widthLeftThisRow -= 1;
				if (widthLeftThisRow >= 0) {
					curRow.add(btn);
					buttons.remove(btn);
				}
			}
			
			//layout current row. Currently forces a max of 3 buttons but can work with more
			if (buttons.isEmpty() || widthLeftThisRow <= 0 || curRow.size() >= 3){
				//re-use this variable for laying out the buttons
				widthLeftThisRow = width - (curRow.size()-1);
				for (RedButton b : curRow){
					widthLeftThisRow -= b.width();
				}
				
				//while we still have space in this row, find the shortest button(s) and extend them
				while (widthLeftThisRow > 0){
					ArrayList<RedButton> shortest = new ArrayList<>();
					RedButton secondShortest = null;
					
					for (RedButton b : curRow) {
						if (shortest.isEmpty()) {
							shortest.add(b);
						} else {
							if (b.width() < shortest.get(0).width()) {
								secondShortest = shortest.get(0);
								shortest.clear();
								shortest.add(b);
							} else if (b.width() == shortest.get(0).width()) {
								shortest.add(b);
							} else if (secondShortest == null || secondShortest.width() > b.width()){
								secondShortest = b;
							}
						}
					}
					
					float widthToGrow;
					
					if (secondShortest == null){
						widthToGrow = widthLeftThisRow / shortest.size();
						widthLeftThisRow = 0;
					} else {
						widthToGrow = secondShortest.width() - shortest.get(0).width();
						if ((widthToGrow * shortest.size()) >= widthLeftThisRow){
							widthToGrow = widthLeftThisRow / shortest.size();
							widthLeftThisRow = 0;
						} else {
							widthLeftThisRow -= widthToGrow * shortest.size();
						}
					}
					
					for (RedButton toGrow : shortest){
						toGrow.setRect(0, 0, toGrow.width()+widthToGrow, toGrow.height());
					}
				}
				
				//finally set positions
				float x = 0;
				for (RedButton b : curRow){
					b.setRect(x, y, b.width(), b.height());
					x += b.width() + 1;
				}
				
				//move to next line and reset variables
				y += BUTTON_HEIGHT+1;
				widthLeftThisRow = width;
				curRow.clear();
			}
		}
		return y - 1;
	}
	
	@Override
	public void hide() {
		super.hide();
		if (INSTANCE == this){
			INSTANCE = null;
		}
	}
}
