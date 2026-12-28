package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Badges;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.GamesInProgress;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.SatoriPixelDungeon;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.journal.Journal;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.InterlevelScene;
import studio.baka.satoripixeldungeon.scenes.IntroScene;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.sprites.ItemSprite;
import studio.baka.satoripixeldungeon.sprites.ItemSpriteSheet;
import studio.baka.satoripixeldungeon.ui.ActionIndicator;
import studio.baka.satoripixeldungeon.ui.IconButton;
import studio.baka.satoripixeldungeon.ui.Icons;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;

/**
 * 新游戏选人窗口（5 个角色头像 + 立绘/介绍图标 + 开始按钮）。
 * 2026-12-29：小屏适配——宽度从固定 150 改为按屏幕夹取（手机竖屏逻辑宽 135），
 * 高度按屏幕夹取；头像按钮宽度、立绘 Avatar 大小按可用空间等比缩放。
 */
public class WndStartGame extends Window {
	
	private static final int WIDTH    = 150;
	private static final int HEIGHT   = 216;

	public WndStartGame(final int slot){
		
		Badges.loadGlobal();
		Journal.loadGlobal();
		
		// 2026-12-29：小屏适配——手机竖屏最小逻辑宽度 135，原固定 150 宽会左右溢出；
		// 高度也按屏幕夹取，头像/立绘/按钮按可用空间缩放。
		int width = Math.max(90, Math.min(WIDTH, (int) WindowFit.maxWidth()));
		int height = Math.max(140, Math.min(HEIGHT, (int) WindowFit.maxHeight()));

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 12 );
		title.hardlight(Window.TITLE_COLOR);
		title.setPos( (width - title.width())/2f, 3);
		PixelScene.align(title);
		add(title);

		float heroBtnSpacing = Math.max(2f, width * 0.03f);
		float heroBtnW = Math.min(HeroBtn.WIDTH, Math.max(16f, (width - heroBtnSpacing * 6f) / 5f));
		float curX = heroBtnSpacing + (width - (heroBtnW * 5 + heroBtnSpacing * 4)) / 2f;

		for (HeroClass cl : HeroClass.values()){
			HeroBtn button = new HeroBtn(cl);
			button.setRect(curX, title.bottom() + 4, heroBtnW, HeroBtn.HEIGHT);
			curX += heroBtnW + heroBtnSpacing;
			add(button);
		}

		ColorBlock separator = new ColorBlock(1, 1, 0xFF222222);
		separator.size(width, 1);
		separator.x = 0;
		separator.y = title.bottom() + 6 + HeroBtn.HEIGHT;
		add(separator);

		float avaTop = separator.y + 2;
		float avaH = Math.max(40f, height - 22f - avaTop);
		HeroPane ava = new HeroPane();
		ava.setRect(4, avaTop, width - 8, avaH);
		add(ava);
		
		RedButton start = new RedButton(Messages.get(this, "start")){
			@Override
			protected void onClick() {
				if (GamesInProgress.selectedClass == null) return;
				
				super.onClick();
				
				GamesInProgress.curSlot = slot;
				Dungeon.hero = null;
				ActionIndicator.action = null;
				InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
				
				if (SPDSettings.intro()) {
					SPDSettings.intro( false );
					Game.switchScene( IntroScene.class );
				} else {
					Game.switchScene( InterlevelScene.class );
				}
			}
			
			@Override
			public void update() {
				if( !visible && GamesInProgress.selectedClass != null){
					visible = true;
				}
				super.update();
			}
		};
		start.visible = false;
		start.setRect(0, height - 20, width, 20);
		add(start);
		
		if (DeviceCompat.isDebug() || Badges.isUnlocked(Badges.Badge.VICTORY)){
			IconButton challengeButton = new IconButton(
					Icons.get( SPDSettings.challenges() > 0 ? Icons.CHALLENGE_ON :Icons.CHALLENGE_OFF)){
				@Override
				protected void onClick() {
					SatoriPixelDungeon.scene().add(new WndChallenges(SPDSettings.challenges(), true) {
						public void onBackPressed() {
							super.onBackPressed();
							icon( Icons.get( SPDSettings.challenges() > 0 ?
									Icons.CHALLENGE_ON :Icons.CHALLENGE_OFF ) );
						}
					} );
				}
				
				@Override
				public void update() {
					if( !visible && GamesInProgress.selectedClass != null){
						visible = true;
					}
					super.update();
				}
			};
			challengeButton.setRect(width - 20, height - 20, 20, 20);
			challengeButton.visible = false;
			add(challengeButton);
			
		} else {
			Dungeon.challenges = 0;
			SPDSettings.challenges(0);
		}
		
		resize(width, height);
		
	}
	
	private static class HeroBtn extends Button {
		
		private final HeroClass cl;
		
		private Image hero;
		
		private static final int WIDTH = 28;
		private static final int HEIGHT = 24;
		
		HeroBtn ( HeroClass cl ){
			super();
			
			this.cl = cl;
			
			if (cl == HeroClass.WARRIOR){
				hero = new Image(Assets.WARRIOR, 0, 216, 36, 36);
				hero.scale.set(0.65f);
			} else if (cl == HeroClass.MAGE){
				hero = new Image(Assets.MAGE, 0, 216, 36, 36);
				hero.scale.set(0.65f);
			} else if (cl == HeroClass.ROGUE){
				hero = new Image(Assets.ROGUE, 0, 216, 36, 36);
				hero.scale.set(0.65f);
			} else if (cl == HeroClass.HUNTRESS){
				hero = new Image(Assets.HUNTRESS, 0, 216, 36, 36);
				hero.scale.set(0.65f);
			} else if (cl == HeroClass.MAHOU_SHOUJO){
			    hero = new Image(Assets.MAHOU_SHOUJO, 0, 216, 36, 36);
				hero.scale.set(0.65f);
            }
			add(hero);
			
		}
		
		@Override
		protected void layout() {
			super.layout();
			if (hero != null){
				// 按钮宽度随屏宽缩小时同步缩小头像
				float s = Math.min(0.65f, Math.min(width, height) / 36f);
				hero.scale.set(Math.max(0.2f, s));
				hero.x = x + (width - hero.width()) / 2f;
				hero.y = y + (height - hero.height()) / 2f;
				PixelScene.align(hero);
			}
		}
		
		@Override
		public void update() {
			super.update();
			if (cl != GamesInProgress.selectedClass){
				if (cl.isLocked()){
					hero.brightness(0.3f);
				} else {
					hero.brightness(0.6f);
				}
			} else {
				hero.brightness(1f);
			}
		}
		
		@Override
		protected void onClick() {
			super.onClick();
			
			if(cl.isLocked()){
				SatoriPixelDungeon.scene().add(
						new WndMessage(cl.unlockMsg()));
			} else {
				GamesInProgress.selectedClass = cl;
			}
		}
	}
	
	private static class HeroPane extends Component {
		
		private HeroClass cl;
		
		private Image avatar;
		
		private IconButton heroItem;
		private IconButton heroLoadout;
		private IconButton heroMisc;
		private IconButton heroSubclass;
		
		private RenderedTextBlock name;
		
		private static final int BTN_SIZE = 20;
		
		@Override
		protected void createChildren() {
			super.createChildren();
			
			avatar = new Image(Assets.AVATARS);
			avatar.scale.set(1f);
			add(avatar);
			
			heroItem = new IconButton(){
				@Override
				protected void onClick() {
					if (cl == null) return;
					SatoriPixelDungeon.scene().add(new WndMessage(Messages.get(cl, cl.name() + "_desc_item")));
				}
			};
			heroItem.setSize(BTN_SIZE, BTN_SIZE);
			add(heroItem);
			
			heroLoadout = new IconButton(){
				@Override
				protected void onClick() {
					if (cl == null) return;
					SatoriPixelDungeon.scene().add(new WndMessage(Messages.get(cl, cl.name() + "_desc_loadout")));
				}
			};
			heroLoadout.setSize(BTN_SIZE, BTN_SIZE);
			add(heroLoadout);
			
			heroMisc = new IconButton(){
				@Override
				protected void onClick() {
					if (cl == null) return;
					SatoriPixelDungeon.scene().add(new WndMessage(Messages.get(cl, cl.name() + "_desc_misc")));
				}
			};
			heroMisc.setSize(BTN_SIZE, BTN_SIZE);
			add(heroMisc);
			
			heroSubclass = new IconButton(new ItemSprite(ItemSpriteSheet.MASTERY, null)){
				@Override
				protected void onClick() {
					if (cl == null) return;
					StringBuilder msg = new StringBuilder(Messages.get(cl, cl.name() + "_desc_subclasses"));
					for (HeroSubClass sub : cl.subClasses()){
						msg.append("\n\n").append(sub.desc());
					}
					SatoriPixelDungeon.scene().add(new WndMessage(msg.toString()));
				}
			};
			heroSubclass.setSize(BTN_SIZE, BTN_SIZE);
			add(heroSubclass);
			
			name = PixelScene.renderTextBlock(12);
			add(name);
			
			visible = false;
		}
		
		@Override
		protected void layout() {
			super.layout();

			// 2026-12-29：小屏自适应——按钮行固定在底部，名字在按钮上方，头像按剩余高度/宽度等比缩放
			float btnY = y + Math.max(0f, height - BTN_SIZE);
			float nameY = Math.max(y, btnY - name.height() - 1f);
			float availH = Math.max(0f, nameY - 2f - y);
			if (avatar.width > 0 && avatar.height > 0 && width > 0 && height > 0) {
				float s = Math.min(1f, Math.min(width / avatar.width, availH / avatar.height));
				avatar.scale.set(Math.max(0.01f, s));
			}
			avatar.x = x + (width - avatar.width()) / 2f;
			avatar.y = y + Math.max(0f, (availH - avatar.height()) / 2f);
			PixelScene.align(avatar);

			name.setPos(
					x + (width - name.width()) / 2f,
					nameY
			);
			PixelScene.align(name);

			// buttons in a row under the name
			float btnX = x + (width - BTN_SIZE * 4) / 2f;
			heroItem.setPos(btnX, btnY);
			heroLoadout.setPos(btnX + BTN_SIZE, btnY);
			heroMisc.setPos(btnX + BTN_SIZE * 2, btnY);
			heroSubclass.setPos(btnX + BTN_SIZE * 3, btnY);
		}
		
		@Override
		public synchronized void update() {
			super.update();
			if (GamesInProgress.selectedClass != cl){
				cl = GamesInProgress.selectedClass;
				if (cl != null) {
					avatar.frame(cl.ordinal() * 120, 0, 120, 96);
					
					name.text(Messages.capitalize(cl.title()));
					
					switch(cl){
						case WARRIOR:
							heroItem.icon(new ItemSprite(ItemSpriteSheet.SEAL, null));
							heroLoadout.icon(new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD, null));
							heroMisc.icon(new ItemSprite(ItemSpriteSheet.RATION, null));
							break;
						case MAGE:
							heroItem.icon(new ItemSprite(ItemSpriteSheet.MAGES_STAFF, null));
							heroLoadout.icon(new ItemSprite(ItemSpriteSheet.HOLDER, null));
							heroMisc.icon(new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE, null));
							break;
						case ROGUE:
							heroItem.icon(new ItemSprite(ItemSpriteSheet.ARTIFACT_CLOAK, null));
							heroLoadout.icon(new ItemSprite(ItemSpriteSheet.DAGGER, null));
							heroMisc.icon(Icons.get(Icons.DEPTH));
							break;
						case HUNTRESS:
							heroItem.icon(new ItemSprite(ItemSpriteSheet.SPIRIT_BOW, null));
							heroLoadout.icon(new ItemSprite(ItemSpriteSheet.GLOVES, null));
							heroMisc.icon(new Image(Assets.TILES_SEWERS, 112, 96, 16, 16 ));
							break;
						case MAHOU_SHOUJO:
							heroItem.icon(new ItemSprite(ItemSpriteSheet.MAGES_STAFF,null));
							heroLoadout.icon(new ItemSprite(ItemSpriteSheet.REAGENTOFPELLOUXITE, null));
							heroMisc.icon(new ItemSprite(ItemSpriteSheet.WAND_DISINTEGRATION, null));
							break;
					}
					
					layout();
					
					visible = true;
				} else {
					visible = false;
				}
			}
		}
	}

}
