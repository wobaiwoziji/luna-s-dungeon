package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.buffs.SignalBoost;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;

/**
 * 阿尔法的信号球横排 UI（数据与规则在 {@code actors.hero.SignalOrbs}）。
 *
 * <p>【布局与交互】
 * <ul>
 *   <li>位置：GameScene 中放在工具栏（物品栏）正上方，高度 {@link #HEIGHT}=18；仅 WARRIOR 存活时显示
 *       （{@link #isActiveHero()}；GameScene.layoutTags 会为它把日志/标签上移同样高度）。</li>
 *   <li>对齐/堆积（用户确认的方案：“右对齐、固定12格向右填”）：整排始终占屏幕<b>右侧固定 12 格</b>宽
 *       （{@link #BANK_W} = 12×12−2 = 142px，贴右边缘 {@link #RIGHT_MARGIN}=3）；可见球从这 12 格的
 *       <b>最左一格开始，从左往右依次填充</b>（第 1 个球在 bank 最左格，新球加在已有球的右边，
 *       旧球位置不动）；球少时整排不会贴住右边缘。只显示最新/最右的 {@code SignalOrbs.MAX_VISIBLE}=12 个
 *       （超过 12 个时窗口右移：最旧的可见球被挤出，剩余球左移补齐）；最多存储 20 个。
 *       注意：6a92aed 的左对齐、以及之前贴右边缘从右往左推的版本都已被用户否掉，现在是固定 12 格 bank。</li>
 *   <li>尺寸：球 10×10（{@link #ORB}），格距 {@link #SLOT}=12（球间 2px 空位正好放 2×2 白点）。
 *       选 10px 是因为 uiCamera 宽度只有约 154~160（桌面 160），12 个 14px 球会放不下。</li>
 *   <li>分隔白点：按 SignalOrbs.groups() 的组号，相邻两球若“不同组且至少一个成组”就在两格之间的 2px
 *       空位画 2×2 白点（{@link #needsDot}），所以组与未成组球之间、组与组之间都有白点。</li>
 *   <li>贴图：signal_orbs.png（32×10：红/蓝/黄 10×10 三帧 + 白点帧 (30,0,2,2)），
 *       生成脚本 D:\temp\luna-art\make_signal_orbs.py。</li>
 *   <li>点击：{@link OrbButton#onClick()} -> SignalOrbs.consumeAt(index) 返回消耗数量 ->
 *       若点到蓝球则 SignalBoost.activate(hero, 数量)（蓝球强化：1/2/3 级，3 个还给二倍速）。
 *       消耗后剩余球从 bank 最左格重新向右紧凑填充。</li>
 *   <li>刷新：update() 每帧对比 SignalOrbs.revision()，变了就重新 layout；新球会有一个 0.16s 的放大脉冲。</li>
 * </ul>
 *
 * <p>【怎么改】位置改 HEIGHT / 这里的 setRect（GameScene）；球大小改 ORB 并同步重生成贴图
 * （make_signal_orbs.py 的 N/ORB）；格距改 SLOT（需 ≥ ORB+2 才能容纳白点）；边距改 RIGHT_MARGIN；
 * 分隔规则改 needsDot；点击效果改 OrbButton.onClick；颜色帧顺序与 SignalOrbs.RED/BLUE/YELLOW 对应。
 * 布局见 refresh() 的 bankLeft + k*SLOT（固定 12 格，向右填，勿改回左对齐或贴右推挤）。
 */
public class SignalOrbBar extends Component {

    public static final int HEIGHT = 18;

    private static final int ORB = 10;          // 单个信号球像素尺寸（贴图帧 10×10）
    private static final int SLOT = 12;         // 每格宽（球 10 + 2px 空位放 2×2 白点）
    private static final int RIGHT_MARGIN = 3;  // 固定 12 格区域距屏幕右边缘
    private static final int MAX = SignalOrbs.MAX_VISIBLE;   // 固定 12 格
    private static final int BANK_W = MAX * SLOT - (SLOT - ORB); // 12*12-2 = 142px

    private OrbButton[] orbs;
    private Image[] dots;
    private int lastRevision = -1;
    private int lastCount = -1;

    public static boolean isActiveHero() {
        return Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.WARRIOR;
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        orbs = new OrbButton[MAX];
        for (int i = 0; i < MAX; i++) {
            orbs[i] = new OrbButton();
            orbs[i].visible = false;
            add(orbs[i]);
        }
        dots = new Image[MAX];
        for (int i = 0; i < MAX; i++) {
            dots[i] = new Image("signal_orbs.png");
            dots[i].frame(3 * ORB, 0, 2, 2);   // 白点帧在贴图最右端 (30,0)
            dots[i].visible = false;
            add(dots[i]);
        }
    }

    @Override
    public void update() {
        super.update();
        boolean alpha = isActiveHero() && Dungeon.hero.isAlive();
        visible = alpha;
        if (!alpha) {
            for (int i = 0; i < MAX; i++) {
                orbs[i].visible = false;
                dots[i].visible = false;
            }
            return;
        }
        if (SignalOrbs.revision() != lastRevision) {
            refresh();
        }
    }

    public void refresh() {
        lastRevision = SignalOrbs.revision();
        int n = SignalOrbs.size();
        boolean gained = lastCount >= 0 && n > lastCount;
        lastCount = n;

        int start = Math.max(0, n - SignalOrbs.MAX_VISIBLE);
        int count = n - start;
        int[] group = SignalOrbs.groups();

        // “右对齐、固定12格向右填”：bank 为屏幕右侧固定 12 格区域（宽 BANK_W，右边缘距屏幕 RIGHT_MARGIN）。
        // 可见球（start..n-1，旧的在前/左，新的在后/右）从 bank 最左格 k=0 开始依次向右摆放：
        // 新球出现在已有球右侧、旧球不动；球少时整排停在 bank 左侧，不贴右边缘。
        // 超过 12 个时 start 右移，窗口跟随最新 12 个，消耗后剩余球从最左格重新紧凑填充。
        float bankLeft = Math.round(x + Math.max(0f, width - RIGHT_MARGIN - BANK_W));
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = start + k;
                OrbButton b = orbs[k];
                b.setOrb(idx, SignalOrbs.colorAt(idx), gained && k == count - 1);
                b.setSize(ORB, ORB);
                b.setPos(Math.round(bankLeft + k * SLOT), curY);
                b.visible = true;
                if (k < count - 1 && needsDot(group, idx, idx + 1)) {
                    Image d = dots[k];
                    // 白点放在第 k 格与第 k+1 格之间的 2px 空位里
                    d.x = Math.round(bankLeft + k * SLOT + ORB);
                    d.y = Math.round(curY + (ORB - d.height) / 2f);
                    d.visible = true;
                } else {
                    dots[k].visible = false;
                }
            } else {
                orbs[k].visible = false;
                dots[k].visible = false;
            }
        }
    }

    private static boolean needsDot(int[] group, int a, int b) {
        // a white dot separates a group from any other orb / another group
        return group[a] != group[b] && (group[a] != -1 || group[b] != -1);
    }

    private class OrbButton extends Button {

        private Image icon;
        private int orbIndex = -1;
        private float pulse = 0f;

        @Override
        protected void createChildren() {
            super.createChildren();
            icon = new Image("signal_orbs.png");
            icon.frame(0, 0, ORB, ORB);
            icon.origin.set(ORB / 2f, ORB / 2f);
            add(icon);
        }

        @Override
        protected void layout() {
            super.layout();
            if (icon != null) {
                icon.x = x;
                icon.y = y;
            }
        }

        void setOrb(int index, int color, boolean newOrb) {
            orbIndex = index;
            icon.frame(color * ORB, 0, ORB, ORB);
            if (newOrb) pulse = 0.16f;
        }

        @Override
        public void update() {
            super.update();
            if (pulse > 0f) {
                pulse -= Game.elapsed;
                float s = pulse > 0f ? 1f + 0.35f * (pulse / 0.16f) : 1f;
                icon.scale.set(s);
            }
        }

        @Override
        protected void onPointerDown() {
            icon.brightness(1.5f);
        }

        @Override
        protected void onPointerUp() {
            icon.resetColor();
        }

        @Override
        protected void onClick() {
            if (orbIndex < 0 || orbIndex >= SignalOrbs.size()) return;
            int color = SignalOrbs.colorAt(orbIndex);
            int consumed = SignalOrbs.consumeAt(orbIndex);
            // 蓝球：消耗数 1/2/3 -> SignalBoost 等级；3 个额外给 Adrenaline（见 SignalBoost.activate）
            // 红/黄球目前仅消除，无额外效果；要加效果就在这里按 color 分支
            if (color == SignalOrbs.BLUE) SignalBoost.activate(Dungeon.hero, consumed);
            refresh();
        }
    }
}
