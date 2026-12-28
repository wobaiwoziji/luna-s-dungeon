package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.Item;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.items.armor.Armor;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.utils.GLog;

/**
 * 「搭配意识」窗口（用户 2026-12-28）：横 2 × 竖 3 共 6 格的意识卡槽（2 列 3 行）。
 *
 * <p>入口：装有「意识卡槽」（{@code BrokenSeal}）的防具（Armor）界面的新增按钮「搭配意识」
 * （Armor.actions 的 AC_MEMORY）→ {@code WndMemorySlots(armor)}。
 *
 * <p>6 个格子（横 2 列 × 竖 3 行，用户明确：横着 2、竖着 3）：
 * <ul>
 *   <li>空位显示「空」，点击打开背包选择（WndBag.Mode.ALL），只能选 {@link Memory}（意识）→ 从背包取出放入该格
 *       （{@code BrokenSeal.memories[idx]}）；</li>
 *   <li>已搭配显示「意识」，点击把该意识卸下放回背包（背包满则掉在脚下）；</li>
 *   <li>每颗已搭配意识使攻击伤害 +1（Hero.damageRoll 读取 memoryCount()），窗口顶部显示 已搭配 x/6。</li>
 * </ul>
 */
public class WndMemorySlots extends Window {

    private static final int WIDTH = 100;
    private static final float GAP = 2f;
    private static final float SLOT_H = 24f;

    private final Armor armor;

    private RenderedTextBlock countLabel;
    private final RedButton[] slotButtons = new RedButton[6];

    public WndMemorySlots(Armor armor) {
        super();
        this.armor = armor;
        if (armor == null || armor.checkSeal() == null) {
            hide();
            return;
        }
        final studio.baka.satoripixeldungeon.items.BrokenSeal seal = armor.checkSeal();

        RenderedTextBlock title = PixelScene.renderTextBlock("搭配意识（2×3）", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2f, 2f);
        add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock("点击空位镶嵌背包里的意识；点击已搭配意识可卸下", 5);
        tip.maxWidth(WIDTH - 4);
        tip.setPos(2f, title.bottom() + 2f);
        add(tip);

        countLabel = PixelScene.renderTextBlock(6);
        countLabel.setPos(2f, tip.bottom() + 2f);
        add(countLabel);

        float pos = countLabel.bottom() + 4f;
        float slotW = (WIDTH - GAP * 3f) / 2f;
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            RedButton b = new RedButton("空", 7) {
                @Override
                protected void onClick() {
                    if (armor.checkSeal() == null) return;
                    if (armor.checkSeal().memories[idx] == null) {
                        pickMemory(idx);
                    } else {
                        unequipMemory(idx);
                    }
                }
            };
            int col = i % 2;
            int row = i / 2;
            b.setRect(2f + col * (slotW + GAP), pos + row * (SLOT_H + GAP), slotW, SLOT_H);
            add(b);
            slotButtons[i] = b;
        }
        pos += 3 * (SLOT_H + GAP);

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

    /** 点击空位：从背包选择一颗意识放入该格。 */
    private void pickMemory(final int idx) {
        Item.setCurUser(Dungeon.hero);
        GameScene.selectItem(item -> {
            if (item == null) return;
            if (!(item instanceof Memory)) {
                GLog.w("只能搭配「意识」。");
                return;
            }
            if (armor.checkSeal() == null) return;
            Memory m = (Memory) item.detach(Dungeon.hero.belongings.backpack);
            if (m == null) return;
            armor.checkSeal().memories[idx] = m;
            GLog.p("已搭配意识（" + armor.checkSeal().memoryCount() + "/6）");
            refresh();
        }, WndBag.Mode.ALL, "选择要搭配的意识");
    }

    /** 点击已搭配意识：卸下放回背包。 */
    private void unequipMemory(final int idx) {
        if (armor.checkSeal() == null) return;
        Memory m = armor.checkSeal().memories[idx];
        if (m == null) return;
        armor.checkSeal().memories[idx] = null;
        if (!m.collect()) {
            Dungeon.level.drop(m, Dungeon.hero.pos);
        }
        refresh();
    }

    private void refresh() {
        if (armor == null || armor.checkSeal() == null) return;
        int count = armor.checkSeal().memoryCount();
        if (countLabel != null) {
            countLabel.text("已搭配意识：" + count + "/6（每颗攻击伤害 +1）");
        }
        for (int i = 0; i < 6; i++) {
            if (slotButtons[i] != null) {
                slotButtons[i].text(armor.checkSeal().memories[i] != null ? "意识" : "空");
            }
        }
    }
}
