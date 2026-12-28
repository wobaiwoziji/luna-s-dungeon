package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.BrokenSeal;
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
 * 「搭配意识」窗口（用户 2026-12-28）：2 排 × 3 列 共 6 格的意识卡槽（3 列 2 行）。
 *
 * <p>入口：装有「意识卡槽」（{@code BrokenSeal}）的防具（Armor）界面的新增按钮「搭配意识」
 * （Armor.actions 的 AC_MEMORY）→ {@code WndMemorySlots(armor)}。
 *
 * <p>6 个格子的号位（用户 2026-12-28 更正：顺序为 1 2 3 / 4 5 6）：
 * <pre>
 *   1号位  2号位  3号位
 *   4号位  5号位  6号位
 * </pre>
 * {@link #slotForGrid(int)} 把格子索引换算成号位；意识的 {@code slot} 必须与格子号位一致。
 *
 * <p>操作：
 * <ul>
 *   <li>空位显示「X号位」，点击打开背包选择（WndBag.Mode.ALL），只能选号位一致的 {@link Memory}；
 *       放入 {@code BrokenSeal.memories[slot-1]}；</li>
 *   <li>已搭配显示套装短名 + 号位（如「巴顿1」「达尔文2」「腓特烈4」「库莉珂5」），点击把该意识卸下放回背包（背包满则掉在脚下）；</li>
 *   <li>每颗已搭配意识使防御 +1（Hero.drRoll 读取 memoryCount()）；顶部显示已搭配 x/6 与巴顿/达尔文/凯瑟琳/腓特烈/库莉珂套装件数。</li>
 * </ul>
 */
public class WndMemorySlots extends Window {

    private static final int WIDTH = 118;
    private static final float GAP = 2f;
    private static final float SLOT_H = 24f;

    private final Armor armor;

    private RenderedTextBlock countLabel;
    private final RedButton[] slotButtons = new RedButton[6];

    /** 格子索引 i（i%3 = 列 0..2，i/3 = 行 0..1）对应的号位。 */
    public static int slotForGrid(int i) {
        int col = i % 3;
        int row = i / 3;
        return row * 3 + col + 1;
    }

    public WndMemorySlots(Armor armor) {
        super();
        this.armor = armor;
        if (armor == null || armor.checkSeal() == null) {
            hide();
            return;
        }

        RenderedTextBlock title = PixelScene.renderTextBlock("搭配意识（2×3）", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2f, 2f);
        add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock(
                "号位：上排 1 2 3，下排 4 5 6。点空位镶嵌对应号位意识，点已搭配可卸下。", 6);
        tip.maxWidth(WIDTH - 4);
        tip.setPos(2f, title.bottom() + 2f);
        add(tip);

        countLabel = PixelScene.renderTextBlock(6);
        countLabel.maxWidth(WIDTH - 4);
        countLabel.setPos(2f, tip.bottom() + 2f);
        add(countLabel);

        float pos = 30f;
        float slotW = (WIDTH - GAP * 4f) / 3f;
        for (int i = 0; i < 6; i++) {
            final int slot = slotForGrid(i);
            RedButton b = new RedButton("", 7) {
                @Override
                protected void onClick() {
                    if (armor.checkSeal() == null) return;
                    if (armor.checkSeal().memories[slot - 1] == null) {
                        pickMemory(slot);
                    } else {
                        unequipMemory(slot);
                    }
                }
            };
            int col = i % 3;
            int row = i / 3;
            b.setRect(2f + col * (slotW + GAP), pos + row * (SLOT_H + GAP), slotW, SLOT_H);
            add(b);
            slotButtons[i] = b;
        }
        pos += 2 * (SLOT_H + GAP);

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
        // 顶部提示文字行数不固定，用 countLabel.bottom() 校正按钮起点，避免重叠
        float newPos = countLabel.bottom() + 4f;
        float slotW2 = (WIDTH - GAP * 4f) / 3f;
        for (int i = 0; i < 6; i++) {
            int col = i % 3;
            int row = i / 3;
            slotButtons[i].setRect(2f + col * (slotW2 + GAP), newPos + row * (SLOT_H + GAP), slotW2, SLOT_H);
        }
        newPos += 2 * (SLOT_H + GAP);
        close.setRect(0f, newPos, WIDTH, 16f);
        newPos += 16f + 3f;
        resize(WIDTH, (int) Math.ceil(newPos));
    }

    /** 点击空位：从背包选择一张号位一致的意识放入该格。 */
    private void pickMemory(final int slot) {
        Item.setCurUser(Dungeon.hero);
        GameScene.selectItem(item -> {
            if (item == null) return;
            if (!(item instanceof Memory)) {
                GLog.w("只能搭配「意识」。");
                return;
            }
            Memory picked = (Memory) item;
            if (picked.slot != slot) {
                GLog.w("号位不匹配：此格需要 " + slot + " 号位意识（选中的是 " + picked.slot + " 号位）。");
                return;
            }
            if (armor.checkSeal() == null) return;
            Memory m = (Memory) item.detach(Dungeon.hero.belongings.backpack);
            if (m == null) return;
            armor.checkSeal().memories[slot - 1] = m;
            GLog.p("已搭配 " + slot + " 号位 " + m.name() + "（" + armor.checkSeal().memoryCount() + "/6）");
            refresh();
        }, WndBag.Mode.ALL, "选择 " + slot + " 号位的意识");
    }

    /** 点击已搭配意识：卸下放回背包。 */
    private void unequipMemory(final int slot) {
        if (armor.checkSeal() == null) return;
        Memory m = armor.checkSeal().memories[slot - 1];
        if (m == null) return;
        armor.checkSeal().memories[slot - 1] = null;
        if (!m.collect()) {
            Dungeon.level.drop(m, Dungeon.hero.pos);
        }
        refresh();
    }

    private void refresh() {
        if (armor == null || armor.checkSeal() == null) return;
        BrokenSeal seal = armor.checkSeal();
        int count = seal.memoryCount();
        int patton = seal.countSet(Memory.SET_PATTON);
        int darwin = seal.countSet(Memory.SET_DARWIN);
        int catherine = seal.countSet(Memory.SET_CATHERINE);
        int frederick = seal.countSet(Memory.SET_FREDERICK);
        int kuriko = seal.countSet(Memory.SET_KURIKO);
        if (countLabel != null) {
            countLabel.text("已搭配 " + count + "/6（防御 +" + count + "）｜巴顿 " + patton + " 件"
                    + (patton >= 4 ? "（4件套生效）" : patton >= 2 ? "（2件套生效）" : "")
                    + "｜达尔文 " + darwin + " 件"
                    + (darwin >= 4 ? "（4件套生效）" : darwin >= 2 ? "（2件套生效）" : "")
                    + "｜凯瑟琳 " + catherine + " 件"
                    + (catherine >= 4 ? "（4件套生效）" : catherine >= 2 ? "（2件套生效）" : "")
                    + "｜腓特烈 " + frederick + " 件"
                    + (frederick >= 4 ? "（4件套生效）" : frederick >= 2 ? "（2件套生效）" : "")
                    + "｜库莉珂 " + kuriko + " 件"
                    + (kuriko >= 4 ? "（4件套生效）" : kuriko >= 2 ? "（2件套生效）" : ""));
        }
        for (int i = 0; i < 6; i++) {
            if (slotButtons[i] == null) continue;
            int slot = slotForGrid(i);
            Memory m = seal.memories[slot - 1];
            if (m == null) {
                slotButtons[i].text(slot + "号位");
            } else {
                String setLabel;
                if (m.isSet(Memory.SET_DARWIN)) setLabel = "达尔文";
                else if (m.isSet(Memory.SET_CATHERINE)) setLabel = "凯瑟琳";
                else if (m.isSet(Memory.SET_FREDERICK)) setLabel = "腓特烈";
                else if (m.isSet(Memory.SET_KURIKO)) setLabel = "库莉珂";
                else setLabel = "巴顿";
                slotButtons[i].text(setLabel + slot);
            }
        }
    }
}
