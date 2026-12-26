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
 *   <li>对齐：<b>右对齐</b>（整排贴着屏幕右边缘）；球按 SignalOrbs 列表顺序从左往右排，新球加在
 *       列表末尾/右端，所以视觉上整排从右往左生长（新球出现时旧球整体左移一格）。
 *       只显示最新/最右的 {@code SignalOrbs.MAX_VISIBLE}=12 个；最多存储 20 个。
 *       注意：commit 6a92aed 曾把它改成左对齐/从左往右，用户已要求回退为右对齐（保持现状，勿再改）。</li>
 *   <li>分隔白点：按 SignalOrbs.groups() 的组号，相邻两球若“不同组且至少一个成组”就画 2×2 白点
 *       （{@link #needsDot}），所以组与未成组球之间、组与组之间都有白点。</li>
 *   <li>贴图：signal_orbs.png（44×14：红/蓝/黄 14×14 三帧 + 白点帧 (42,0,2,2)），
 *       生成脚本 D:\temp\luna-art\make_signal_orbs.py。</li>
 *   <li>点击：{@link OrbButton#onClick()} -> SignalOrbs.consumeAt(index) 返回消耗数量 ->
 *       若点到蓝球则 SignalBoost.activate(hero, 数量)（蓝球强化：1/2/3 级，3 个还给二倍速）。</li>
 *   <li>刷新：update() 每帧对比 SignalOrbs.revision()，变了就重新 layout；新球会有一个 0.16s 的放大脉冲。</li>
 * </ul>
 *
 * <p>【怎么改】位置改 HEIGHT / 这里的 setRect（GameScene）；球大小改 ORB；间距改 GAP/DOT_W/RIGHT_MARGIN；
 * 分隔规则改 needsDot；点击效果改 OrbButton.onClick；颜色帧顺序与 SignalOrbs.RED/BLUE/YELLOW 对应。
 * 对齐方式见 refresh() 里的 totalW/curX（当前右对齐，用户明确要求保留）。
 */
public class SignalOrbBar extends Component {

    public static final int HEIGHT = 18;

    private static final int ORB = 14;          // 单个信号球像素尺寸
    private static final int GAP = 1;           // 相邻球之间的间隙
    private static final int DOT_W = 5;         // 白点分隔槽宽（2px 白点居中）
    private static final int RIGHT_MARGIN = 3;  // 整排距右边缘（右对齐）
    private static final int MAX = SignalOrbs.MAX_VISIBLE;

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
            dots[i].frame(42, 0, 2, 2);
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

        // 右对齐：先算可见球 + 白点总宽度，再从右往左推起点，球本身按左→右顺序摆放。
        // 新球在列表末尾（最右端），因此新球到来时旧球整体左移一格 = 从右往左堆积。
        float totalW = 0f;
        for (int k = 0; k < count; k++) {
            totalW += ORB;
            if (k < count - 1) totalW += needsDot(group, start + k, start + k + 1) ? DOT_W : GAP;
        }
        float curX = Math.round(x + width - RIGHT_MARGIN - totalW);
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = start + k;
                OrbButton b = orbs[k];
                b.setOrb(idx, SignalOrbs.colorAt(idx), gained && k == count - 1);
                b.setSize(ORB, ORB);
                b.setPos(Math.round(curX), curY);
                b.visible = true;
                curX += ORB;
                if (k < count - 1) {
                    boolean dot = needsDot(group, idx, idx + 1);
                    if (dot) {
                        Image d = dots[k];
                        d.x = Math.round(curX + (DOT_W - d.width) / 2f);
                        d.y = Math.round(curY + (ORB - d.height) / 2f);
                        d.visible = true;
                    } else {
                        dots[k].visible = false;
                    }
                    curX += dot ? DOT_W : GAP;
                }
            } else {
                orbs[k].visible = false;
            }
            if (k >= count - 1) dots[k].visible = false;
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
