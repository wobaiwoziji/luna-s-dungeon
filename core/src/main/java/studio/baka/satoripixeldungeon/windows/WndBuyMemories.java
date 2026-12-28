package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.utils.GLog;

/**
 * 商店 NPC「购买意识」窗口（用户 2026-12-28）：展示巴顿套 6 张不同号位的意识（1..6 号位），
 * 每张固定售价 {@link Memory#PRICE}=110 金币，直接扣 Dungeon.gold（不走 WndTradeItem 的深度倍率）。
 * 窗口内每个号位限购 1 张，重新与 NPC 对话可再次打开。
 */
public class WndBuyMemories extends Window {

    private static final int WIDTH = 124;
    private static final float GAP = 2f;
    private static final float BTN_H = 15f;

    private final boolean[] sold = new boolean[Memory.SLOTS];
    private RenderedTextBlock goldLabel;
    private final RedButton[] buyButtons = new RedButton[Memory.SLOTS];

    public WndBuyMemories() {
        super();

        RenderedTextBlock title = PixelScene.renderTextBlock("购买意识（巴顿）", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2f, 2f);
        add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock("六张号位不同（1..6），每张 110 金币。", 5);
        tip.maxWidth(WIDTH - 4);
        tip.setPos(2f, title.bottom() + 2f);
        add(tip);

        goldLabel = PixelScene.renderTextBlock(6);
        goldLabel.setPos(2f, tip.bottom() + 2f);
        add(goldLabel);

        float pos = goldLabel.bottom() + 4f;
        for (int slot = 1; slot <= Memory.SLOTS; slot++) {
            final int s = slot;
            RedButton b = new RedButton("", 7) {
                @Override
                protected void onClick() {
                    buy(s);
                }
            };
            b.setRect(2f, pos, WIDTH - 4f, BTN_H);
            add(b);
            buyButtons[slot - 1] = b;
            pos += BTN_H + GAP;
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

    private void buy(int slot) {
        if (sold[slot - 1] || Dungeon.hero == null) return;
        if (Dungeon.gold < Memory.PRICE) {
            GLog.w("金币不足（需要 " + Memory.PRICE + " 金币，当前 " + Dungeon.gold + "）。");
            return;
        }
        Dungeon.gold -= Memory.PRICE;
        Memory m = Memory.patton(slot);
        if (!m.collect()) {
            Dungeon.level.drop(m, Dungeon.hero.pos);
        }
        sold[slot - 1] = true;
        GLog.p("购买了「" + m.name() + "」（剩余金币 " + Dungeon.gold + "）");
        refresh();
    }

    private void refresh() {
        if (goldLabel != null) {
            goldLabel.text("当前金币：" + Dungeon.gold);
        }
        for (int slot = 1; slot <= Memory.SLOTS; slot++) {
            RedButton b = buyButtons[slot - 1];
            if (b == null) continue;
            if (sold[slot - 1]) {
                b.text(slot + " 号位 巴顿（已购买）");
                b.enable(false);
            } else {
                b.text("购买 " + slot + " 号位 巴顿（" + Memory.PRICE + " 金币）");
                b.enable(Dungeon.gold >= Memory.PRICE);
            }
        }
    }
}
