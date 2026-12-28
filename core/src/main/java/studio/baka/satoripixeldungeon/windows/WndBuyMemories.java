package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.utils.GLog;

/**
 * 商店 NPC「购买意识」窗口（用户 2026-12-28）：展示「巴顿」「达尔文」「凯瑟琳」「腓特烈」四套意识，
 * 每套 6 张不同号位（1..6 号位），每张固定售价 {@link Memory#PRICE}=110 金币，
 * 直接扣 Dungeon.gold（不走 WndTradeItem 的深度倍率）。
 *
 * <p>布局：每套占 3 行 × 2 列按钮（左列 1/2/3 号位、右列 4/5/6 号位），四套共 12 行按钮，
 * 紧凑排布以适配 640×360 逻辑屏。窗口内每套的每个号位限购 1 张，重新与 NPC 对话可再次打开。
 */
public class WndBuyMemories extends Window {

    private static final int WIDTH = 148;
    private static final float GAP = 2f;
    private static final float BTN_H = 14f;

    private static final String[] SET_KEYS = {Memory.SET_PATTON, Memory.SET_DARWIN, Memory.SET_CATHERINE, Memory.SET_FREDERICK};
    private static final String[] SET_NAMES = {"巴顿", "达尔文", "凯瑟琳", "腓特烈"};

    private final boolean[][] sold = new boolean[SET_KEYS.length][Memory.SLOTS];
    private RenderedTextBlock goldLabel;
    private final RedButton[][] buyButtons = new RedButton[SET_KEYS.length][Memory.SLOTS];

    public WndBuyMemories() {
        super();

        RenderedTextBlock title = PixelScene.renderTextBlock("购买意识（四套）", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2f, 2f);
        add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock(
                "巴顿 / 达尔文 / 凯瑟琳 / 腓特烈，各六张不同号位（1..6），每张 110 金币。", 6);
        tip.maxWidth(WIDTH - 4);
        tip.setPos(2f, title.bottom() + 2f);
        add(tip);

        goldLabel = PixelScene.renderTextBlock(6);
        goldLabel.setPos(2f, tip.bottom() + 2f);
        add(goldLabel);

        float pos = goldLabel.bottom() + 4f;
        float btnW = (WIDTH - GAP * 3f) / 2f;
        for (int s = 0; s < SET_KEYS.length; s++) {
            if (s > 0) pos += 2f;
            RenderedTextBlock head = PixelScene.renderTextBlock("【" + SET_NAMES[s] + "】", 7);
            head.hardlight(Window.TITLE_COLOR);
            head.setPos(2f, pos);
            add(head);
            pos += head.height() + 1f;

            // 3 行 × 2 列：左列 1/2/3 号位，右列 4/5/6 号位
            for (int slot = 1; slot <= Memory.SLOTS; slot++) {
                final int setIndex = s;
                final int slotIndex = slot;
                RedButton b = new RedButton("", 7) {
                    @Override
                    protected void onClick() {
                        buy(setIndex, slotIndex);
                    }
                };
                int col = (slot - 1) / 3;       // 0 左列(1..3)，1 右列(4..6)
                int row = (slot - 1) % 3;
                b.setRect(2f + col * (btnW + GAP), pos + row * (BTN_H + GAP), btnW, BTN_H);
                add(b);
                buyButtons[s][slot - 1] = b;
            }
            pos += 3 * (BTN_H + GAP);
        }

        RedButton close = new RedButton("关闭", 8) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        close.setRect(0f, pos, WIDTH, 16f);
        add(close);
        pos += 16f + 3f;

        refresh();
        resize(WIDTH, (int) Math.ceil(pos));
    }

    private void buy(int setIndex, int slot) {
        if (sold[setIndex][slot - 1] || Dungeon.hero == null) return;
        if (Dungeon.gold < Memory.PRICE) {
            GLog.w("金币不足（需要 " + Memory.PRICE + " 金币，当前 " + Dungeon.gold + "）。");
            return;
        }
        Dungeon.gold -= Memory.PRICE;
        Memory m = new Memory(SET_KEYS[setIndex], slot);
        if (!m.collect()) {
            Dungeon.level.drop(m, Dungeon.hero.pos);
        }
        sold[setIndex][slot - 1] = true;
        GLog.p("购买了「" + m.name() + "」（剩余金币 " + Dungeon.gold + "）");
        refresh();
    }

    private void refresh() {
        if (goldLabel != null) {
            goldLabel.text("当前金币：" + Dungeon.gold);
        }
        for (int s = 0; s < SET_KEYS.length; s++) {
            for (int slot = 1; slot <= Memory.SLOTS; slot++) {
                RedButton b = buyButtons[s][slot - 1];
                if (b == null) continue;
                String label = SET_NAMES[s] + slot;
                if (sold[s][slot - 1]) {
                    b.text(label + " 已购");
                    b.enable(false);
                } else {
                    b.text(label + " " + Memory.PRICE + "金");
                    b.enable(Dungeon.gold >= Memory.PRICE);
                }
            }
        }
    }
}
