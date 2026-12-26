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
 *   <li>对齐/堆积（用户确认的最终方案）：<b>整排右对齐</b>，占屏幕<b>右侧固定 12 格</b>区域
 *       （{@link #BANK_W}=142px，右边缘距屏幕 {@link #RIGHT_MARGIN}=3）；<b>新球在左、老球在右</b>：
 *       老球贴着右边缘不动，新球出现在已有堆的左侧（空出的最左格），并有从左往右滑动到位的动画
 *       （OrbButton 的 slide：-34px → 0，约 0.18s）。球少时整排仍靠右（最老的球在右边缘），
 *       不占满 12 格。只显示最新的 {@code SignalOrbs.MAX_VISIBLE}=12 个（SignalOrbs 列表 0..11，
 *       0=最新/最左，11=最右/最老）；超过 12 个后更老的球隐藏但不丢失（列表 12 之后），消耗后自动补入；
 *       最多存储 20 个。注意不要再改成左对齐或“新球推老球左移”。</li>
 *   <li>尺寸：球 10×10（{@link #ORB}），格距 {@link #SLOT}=12（球间 2px 空位正好放 2×2 白点）。
 *       选 10px 是因为 uiCamera 宽度只有约 154~160（桌面 160），12 个 14px 球会放不下。</li>
 *   <li>分隔白点：按 SignalOrbs.groups() 的组号（从右/老往左/新扫描分组），相邻两球若“不同组且至少
 *       一个成组”就在两格之间的 2px 空位画 2×2 白点（{@link #needsDot}）。</li>
 *   <li>贴图：signal_orbs.png（32×10：红/蓝/黄 10×10 三帧 + 白点帧 (30,0,2,2)），
 *       生成脚本 D:\temp\luna-art\make_signal_orbs.py。</li>
 *   <li>点击：{@link OrbButton#onClick()} -> SignalOrbs.consumeAt(index) 返回消耗数量 ->
 *       若点到蓝球则 SignalBoost.activate(hero, 数量)（蓝球强化：1/2/3 级，3 个还给二倍速）。
 *       消耗后剩余球重新右对齐紧凑排列（老的仍在右，新球在左）。</li>
 *   <li>刷新：update() 每帧对比 SignalOrbs.revision()，变了就重新 layout；新球播放左→右滑动 + 0.16s
 *       放大脉冲。</li>
 * </ul>
 *
 * <p>【怎么改】位置改 HEIGHT / 这里的 setRect（GameScene）；球大小改 ORB 并同步重生成贴图
 * （make_signal_orbs.py 的 N/ORB）；格距改 SLOT（需 ≥ ORB+2 才能容纳白点）；边距改 RIGHT_MARGIN；
 * 分隔规则改 needsDot；点击效果改 OrbButton.onClick；颜色帧顺序与 SignalOrbs.RED/BLUE/YELLOW 对应。
 * 布局见 refresh()：count=min(n,12)，firstSlot=12-count，第 k 个可见球（k=0 最新）放 firstSlot+k 格，
 * 即“新在左、老在右、整排靠右”；滑动动画在 OrbButton.SLIDE_DIST/SLIDE_TIME 与 update()。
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

        // SignalOrbs 列表 左→右 = 新→老：index 0 最新；可见最新的 min(n,12) 个（下标 0..count-1）。
        // 右对齐固定 12 格 bank：占用的格子为 [firstSlot .. 11]，k=0（最新）在 firstSlot（左），
        // k=count-1（这 12 个里最老）在 11 格（右边缘）→ 新球在左、老球在右、整排靠右。
        // n<=12 时 firstSlot=12-n（球少时不占满，最老的球仍贴右边缘）；n>12 时 firstSlot=0。
        // 新球（k=0）出现时 OrbButton 播放 -SLIDE_DIST → 0 的滑动（从左向右滑入堆中）。
        int count = Math.min(n, SignalOrbs.MAX_VISIBLE);
        int firstSlot = MAX - count;
        int[] group = SignalOrbs.groups();

        float bankLeft = Math.round(x + Math.max(0f, width - RIGHT_MARGIN - BANK_W));
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = k;                      // 列表下标 = 可见顺序（0 最新/最左）
                int slot = firstSlot + k;
                OrbButton b = orbs[k];
                b.setOrb(idx, SignalOrbs.colorAt(idx), gained && k == 0);
                b.setSize(ORB, ORB);
                b.setPos(Math.round(bankLeft + slot * SLOT), curY);
                b.visible = true;
                if (k < count - 1 && needsDot(group, idx, idx + 1)) {
                    Image d = dots[k];
                    // 白点放在第 slot 格与第 slot+1 格之间的 2px 空位里
                    d.x = Math.round(bankLeft + slot * SLOT + ORB);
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
        // 新球入场滑动：图标先在真实格位左侧 SLIDE_DIST 像素处，再从左往右滑到格位（slide -> 0）
        private static final float SLIDE_DIST = 34f;   // 起始左偏移（约 3 格）
        private static final float SLIDE_TIME = 0.18f; // 滑到位所需秒数
        private float slide = 0f;                      // <=0：当前相对格位的左偏移（px）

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
            if (index != orbIndex && !newOrb) slide = 0f; // 复用按钮给别的球时不要带着旧滑动
            orbIndex = index;
            icon.frame(color * ORB, 0, ORB, ORB);
            if (newOrb) {
                // 新球：从左侧滑入 + 轻微放大脉冲（先从格位左边开始，向右滑到格位）
                pulse = 0.16f;
                slide = -SLIDE_DIST;
            }
        }

        @Override
        public void update() {
            super.update();
            if (pulse > 0f) {
                pulse -= Game.elapsed;
                float s = pulse > 0f ? 1f + 0.35f * (pulse / 0.16f) : 1f;
                icon.scale.set(s);
            }
            if (slide < 0f) {
                // 匀速从左往右滑到格位（负偏移 -> 0）
                slide = Math.min(0f, slide + (SLIDE_DIST / SLIDE_TIME) * Game.elapsed);
            }
            if (icon != null) icon.x = x + slide;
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
