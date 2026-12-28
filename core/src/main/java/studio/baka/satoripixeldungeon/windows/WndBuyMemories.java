package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.utils.GLog;
import com.watabou.noosa.ui.Component;

/**
 * 商店 NPC「购买意识」窗口（用户 2026-12-28）：展示「巴顿」「达尔文」「凯瑟琳」「腓特烈」「库莉珂」五套意识，
 * 每套 6 张不同号位（1..6 号位），每张固定售价 {@link Memory#PRICE}=110 金币，
 * 直接扣 Dungeon.gold（不走 WndTradeItem 的深度倍率）。
 *
 * <p>布局：每套占 3 行 × 2 列按钮（左列 1/2/3 号位、右列 4/5/6 号位），五套共 15 行按钮，
 * 紧凑排布以适配 640×360 逻辑屏。窗口内每套的每个号位限购 1 张，重新与 NPC 对话可再次打开。
 *
 * <p>2026-12-29：宽度按屏幕宽度自适应（min(148, 屏宽-6)，手机竖屏 135 逻辑宽时为 129）避免标题/提示左右溢出；
 * 内容放入 ScrollPane（超出屏幕高度可上下滑动），底部「关闭」固定；ScrollPane onClick 按 content 坐标转发购买按钮点击。
 */
public class WndBuyMemories extends Window {

    /** 窗口宽度：常规 148，但不超过屏幕宽度 - 6（手机竖屏 135 逻辑宽时 129，避免文字/标题左右溢出）。 */
    private final float width;
    private static final float GAP = 2f;
    private static final float BTN_H = 14f;

    private static final String[] SET_KEYS = {Memory.SET_PATTON, Memory.SET_DARWIN, Memory.SET_CATHERINE, Memory.SET_FREDERICK, Memory.SET_KURIKO};
    private static final String[] SET_NAMES = {"巴顿", "达尔文", "凯瑟琳", "腓特烈", "库莉珂"};

    private final boolean[][] sold = new boolean[SET_KEYS.length][Memory.SLOTS];
    private RenderedTextBlock goldLabel;
    private final RedButton[][] buyButtons = new RedButton[SET_KEYS.length][Memory.SLOTS];

    public WndBuyMemories() {
        super();

        // 2026-12-29：宽度适配屏幕（手机竖屏不再左右溢出）；内容放入 ScrollPane，内容超高时可滑动，
        // 底部「关闭」固定不滚。ScrollPane 的 PointerController 会拦截点击，这里用 onClick 按内容坐标转发。
        float uiW = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 400f;
        float uiH = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 240f;
        width = Math.min(148f, Math.max(100f, uiW - 6f));
        Component content = new Component();

        RenderedTextBlock title = PixelScene.renderTextBlock("购买意识（五套）", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((width - title.width()) / 2f, 2f);
        content.add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock(
                "巴顿 / 达尔文 / 凯瑟琳 / 腓特烈 / 库莉珂，各六张不同号位（1..6），每张 110 金币。", 6);
        tip.maxWidth((int) Math.max(60f, width - 4f));
        tip.setPos(2f, title.bottom() + 2f);
        content.add(tip);

        goldLabel = PixelScene.renderTextBlock(6);
        goldLabel.maxWidth((int) Math.max(60f, width - 4f));
        goldLabel.setPos(2f, tip.bottom() + 2f);
        content.add(goldLabel);

        float pos = goldLabel.bottom() + 4f;
        float btnW = (width - GAP * 3f) / 2f;
        for (int s = 0; s < SET_KEYS.length; s++) {
            if (s > 0) pos += 2f;
            RenderedTextBlock head = PixelScene.renderTextBlock("【" + SET_NAMES[s] + "】", 7);
            head.hardlight(Window.TITLE_COLOR);
            head.setPos(2f, pos);
            content.add(head);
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
                content.add(b);
                buyButtons[s][slot - 1] = b;
            }
            pos += 3 * (BTN_H + GAP);
        }

        refresh();
        content.setSize(width, Math.max(1f, pos));
        float maxPaneH = Math.max(60f, uiH - 34f);
        float paneH = Math.min(pos, maxPaneH);
        // 2026-12-29：先 resize 窗口更新相机，再 setRect ScrollPane，避免内容相机偏移导致错位
        resize((int) Math.ceil(width), (int) Math.ceil(paneH + 3f + 16f + 3f));

        ScrollPane list = new ScrollPane(content) {
            @Override
            public void onClick(float x, float y) {
                for (int s = 0; s < SET_KEYS.length; s++) {
                    for (int slot = 1; slot <= Memory.SLOTS; slot++) {
                        RedButton b = buyButtons[s][slot - 1];
                        if (b == null || b.parent == null || !b.visible || !b.active) continue;
                        if (b.inside(x, y)) {
                            buy(s, slot);
                            return;
                        }
                    }
                }
            }
        };
        add(list);
        list.setRect(0f, 0f, width, paneH);

        RedButton close = new RedButton("关闭", 8) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        close.setRect(0f, paneH + 3f, width, 16f);
        add(close);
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
