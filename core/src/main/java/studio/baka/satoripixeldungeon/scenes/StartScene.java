package studio.baka.satoripixeldungeon.scenes;

import studio.baka.satoripixeldungeon.*;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.journal.Journal;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.ui.*;
import studio.baka.satoripixeldungeon.windows.WndGameInProgress;
import studio.baka.satoripixeldungeon.windows.WndStartGame;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Button;

import java.util.ArrayList;
import java.util.Objects;

/**
 * 存档槽选择/主界面（继续游戏槽位 + 新建游戏）。
 * 2026-12-29：槽位宽度/高度/间距按屏幕自适应，5 个槽位在小屏或横屏下不超出画面。
 */
public class StartScene extends PixelScene {

    private static final int SLOT_WIDTH = 120;
    private static final int SLOT_HEIGHT = 30;

    @Override
    public void create() {
        super.create();

        Badges.loadGlobal();
        Journal.loadGlobal();

        uiCamera.visible = false;

        int w = Camera.main.width;
        int h = Camera.main.height;

        FoliaTitleBackground bg = new FoliaTitleBackground();
        bg.setSize(w, h);
        add(bg);

        ExitButton btnExit = new ExitButton();
        btnExit.setPos(w - btnExit.width(), 0);
        add(btnExit);

        RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos(
                (w - title.width()) / 2f,
                (20 - title.height()) / 2f
        );
        align(title);
        add(title);

        ArrayList<GamesInProgress.Info> games = GamesInProgress.checkAll();

        // 2026-12-29：存档槽位宽高按屏幕自适应（手机竖屏/横屏 5 个槽位不超出画面）
        int slotW = Math.min(SLOT_WIDTH, Math.max(80, w - 12));
        int slotGap = SPDSettings.landscape() ? 5 : 10;
        int slotCount = Math.min(GamesInProgress.MAX_SLOTS, games.size() + 1);
        int slotH = SLOT_HEIGHT;
        float topReserved = SPDSettings.landscape() ? 26f : 30f;
        float avail = Math.max(60f, h - topReserved - 6f);
        while (slotCount * slotH + (slotCount - 1) * slotGap > avail && slotH > 20) {
            slotH--;
        }
        while (slotCount * slotH + (slotCount - 1) * slotGap > avail && slotGap > 2) {
            slotGap--;
        }
        int slotsHeight = slotCount * slotH + (slotCount - 1) * slotGap;

        float yPos = Math.max(topReserved, (h - slotsHeight) / 2f);
        if (yPos + slotsHeight > h - 4f) yPos = Math.max(0f, h - 4f - slotsHeight);

        for (GamesInProgress.Info game : games) {
            SaveSlotButton existingGame = new SaveSlotButton();
            existingGame.set(game.slot);
            existingGame.setRect((w - slotW) / 2f, yPos, slotW, slotH);
            yPos += slotH + slotGap;
            align(existingGame);
            add(existingGame);

        }

        if (games.size() < GamesInProgress.MAX_SLOTS) {
            SaveSlotButton newGame = new SaveSlotButton();
            newGame.set(GamesInProgress.firstEmpty());
            newGame.setRect((w - slotW) / 2f, yPos, slotW, slotH);
            align(newGame);
            add(newGame);
        }

        GamesInProgress.curSlot = 0;

        fadeIn();

    }

    @Override
    protected void onBackPressed() {
        SatoriPixelDungeon.switchNoFade(TitleScene.class);
    }

    private static class SaveSlotButton extends Button {

        private NinePatch bg;

        private Image hero;
        private RenderedTextBlock name;

        private Image steps;
        private BitmapText depth;
        private Image classIcon;
        private BitmapText level;

        private int slot;
        private boolean newGame;

        @Override
        protected void createChildren() {
            super.createChildren();

            bg = Chrome.get(Chrome.Type.GEM);
            add(Objects.requireNonNull(bg));

            name = PixelScene.renderTextBlock(9);
            add(name);
        }

        public void set(int slot) {
            this.slot = slot;
            GamesInProgress.Info info = GamesInProgress.check(slot);
            newGame = info == null;
            if (newGame) {
                name.text(Messages.get(StartScene.class, "new"));

                if (hero != null) {
                    remove(hero);
                    hero = null;
                    remove(steps);
                    steps = null;
                    remove(depth);
                    depth = null;
                    remove(classIcon);
                    classIcon = null;
                    remove(level);
                    level = null;
                }
            } else {

                if (info.subClass != HeroSubClass.NONE) {
                    name.text(Messages.titleCase(info.subClass.title()));
                } else {
                    name.text(Messages.titleCase(info.heroClass.title()));
                }

                if (hero == null) {
                    hero = new Image(info.heroClass.spritesheet(), 0, 36 * info.armorTier, 36, 36);
                    hero.scale.set(0.75f);
                    add(hero);

                    steps = new Image(Icons.get(Icons.DEPTH));
                    add(steps);
                    depth = new BitmapText(PixelScene.pixelFont);
                    add(depth);

                    classIcon = new Image(Icons.get(info.heroClass));
                    add(classIcon);
                    level = new BitmapText(PixelScene.pixelFont);
                    add(level);
                } else {
                    hero.copy(new Image(info.heroClass.spritesheet(), 0, 36 * info.armorTier, 36, 36));

                    classIcon.copy(Objects.requireNonNull(Icons.get(info.heroClass)));
                }

                depth.text(Integer.toString(info.depth));
                depth.measure();

                level.text(Integer.toString(info.level));
                level.measure();

                if (info.challenges > 0) {
                    name.hardlight(Window.TITLE_COLOR);
                    depth.hardlight(Window.TITLE_COLOR);
                    level.hardlight(Window.TITLE_COLOR);
                } else {
                    name.resetColor();
                    depth.resetColor();
                    level.resetColor();
                }

            }

            layout();
        }

        @Override
        protected void layout() {
            super.layout();

            bg.x = x;
            bg.y = y;
            bg.size(width, height);

            if (hero != null) {
                // 2026-12-29：槽位高度缩小时头像跟着缩小，避免超出槽位
                float hs = Math.min(0.75f, Math.max(0.2f, (height - 2f) / 36f));
                hero.scale.set(hs);
                hero.x = x + 8;
                hero.y = y + (height - hero.height()) / 2f;
                align(hero);

                name.setPos(
                        hero.x + hero.width() + 6,
                        y + (height - name.height()) / 2f
                );
                align(name);

                classIcon.x = x + width - 24 + (16 - classIcon.width()) / 2f;
                classIcon.y = y + (height - classIcon.height()) / 2f;
                align(classIcon);

                level.x = classIcon.x + (classIcon.width() - level.width()) / 2f;
                level.y = classIcon.y + (classIcon.height() - level.height()) / 2f + 1;
                align(level);

                steps.x = x + width - 40 + (16 - steps.width()) / 2f;
                steps.y = y + (height - steps.height()) / 2f;
                align(steps);

                depth.x = steps.x + (steps.width() - depth.width()) / 2f;
                depth.y = steps.y + (steps.height() - depth.height()) / 2f + 1;
                align(depth);

            } else {
                name.setPos(
                        x + (width - name.width()) / 2f,
                        y + (height - name.height()) / 2f
                );
                align(name);
            }


        }

        @Override
        protected void onClick() {
            if (newGame) {
                SatoriPixelDungeon.scene().add(new WndStartGame(slot));
            } else {
                SatoriPixelDungeon.scene().add(new WndGameInProgress(slot));
            }
        }
    }
}
