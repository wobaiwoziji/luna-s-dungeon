package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.buffs.SignalBoost;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;

import java.util.HashMap;
import java.util.Map;

/**
 * 阿尔法的信号球横排 UI（数据与规则在 {@code actors.hero.SignalOrbs}）。
 *
 * <p>【布局与交互】
 * <ul>
 *   <li>位置：GameScene 中放在工具栏（物品栏）正上方，高度 {@link #HEIGHT}=18；仅 WARRIOR 存活时显示
 *       （{@link #isActiveHero()}；GameScene.layoutTags 会为它把日志/标签上移同样高度）。</li>
 *   <li>对齐/堆积（用户确认的最终方案）：<b>整排右对齐</b>，占屏幕<b>右侧固定 12 格</b>区域
 *       （{@link #BANK_W}=142px，右边缘距屏幕 {@link #RIGHT_MARGIN}=3）；<b>新球在左、老球在右</b>，
 *       球少时整排仍靠右（最老球贴右边缘），不占满 12 格。
 *       屏幕上最多显示 {@link SignalOrbs#MAX_VISIBLE}=12 个 = SignalOrbs 列表的<b>末尾 12 个（最老的 12 个）</b>；
 *       新球插入列表最左（index 0）。<b>新球不会顶掉老球</b>：已经显示满 12 个时，新获得的球只是堆在左侧
 *       隐藏不显示（最多隐藏 8 个，总容量 20）；在可见行消耗球后，隐藏球从最左格<b>从左往右滑动填充</b>，
 *       被消掉位置右侧的球位置不变、左侧的球向右滑一格补位（用 SignalOrbs.idAt 的稳定 id +
 *       上一帧位置 prevPos 计算每个球的滑入/位移起点）。
 *       动画：新球或从隐藏补入的球从格位左侧 {@code SLIDE_DIST=34px} 处滑到格位；已在屏上的球换格位则
 *       从旧格位滑到新格位（startSlide(oldX - targetX)），都是向左→右滑动。</li>
 *   <li>尺寸：球 10×10（{@link #ORB}），格距 {@link #SLOT}=12（球间 2px 空位正好放 2×2 白点）。
 *       选 10px 是因为 uiCamera 宽度只有约 154~160（桌面 160），12 个 14px 球会放不下。</li>
 *   <li>分隔白点：按 SignalOrbs.groups() 的组号 —— 分组看<b>相邻连续的同色球</b>、<b>从右往左</b>判定：
 *       连续同色每 3 个成一组（从段的右端起取），剩下的左边 2 个相邻同色球为二连组，剩 1 个散球；
 *       不相邻的同色球不算一组。相邻两球若“不同组且至少一个成组”就在两格之间的 2px 空位画 2×2
 *       白点（{@link #needsDot}）：同组（三连组/二连组）内部无白点；其余相邻球之间都有白点——
 *       组的左/右边界有下一颗球（无论散球还是另一组）就画点，两个相邻散球（各自算独立单位）之间
 *       也画点。参考图示例 [B][BBB][Y][RR][BBB] → B·BBB·Y·RR·BBB。</li>
 *   <li>贴图：signal_orbs.png（32×10：红/蓝/黄 10×10 三帧 + 白点帧在 (30,4,2,2)），
 *       生成脚本 D:\temp\luna-art\make_signal_orbs.py（白点位图在 sheet 第 4~5 行，frame 必须带 y=4）。</li>
 *   <li>点击：{@link OrbButton#onClick()} -> SignalOrbs.consumeAt(index) 返回消耗数量 ->
 *       若点到蓝球则 SignalBoost.activate(hero, 数量)（蓝球强化：1/2/3 级，3 个还给二倍速）。
 *       消耗后剩余球重新右对齐紧凑排列（老的仍在右，隐藏的新球从左侧补入显示）。</li>
 *   <li>刷新：update() 每帧对比 SignalOrbs.revision()，变了就调用 refresh()；进入可见行或换格位的球播放
 *       左→右滑动（新进场的还带 0.16s 放大脉冲）。</li>
 * </ul>
 *
 * <p>【怎么改】位置改 HEIGHT / 这里的 setRect（GameScene）；球大小改 ORB 并同步重生成贴图
 * （make_signal_orbs.py 的 N/ORB）；格距改 SLOT（需 ≥ ORB+2 才能容纳白点）；边距改 RIGHT_MARGIN；
 * 分隔规则改 needsDot；点击效果改 OrbButton.onClick；颜色帧顺序与 SignalOrbs.RED/BLUE/YELLOW 对应。
 * 布局见 refresh()：count=min(n,12)，start=n-count（可见=末尾最老 count 个），firstSlot=12-count，
 * 第 k 个可见球（k=0 较新）放 firstSlot+k 格 → k=count-1（最老、列表末尾）在 11 格（右边缘）。
 * 滑动动画在 OrbButton.startSlide()/update()（SLIDE_DIST=34, SLIDE_SPEED=260px/s 上限）。
 * 关键：新球不顶掉老球 —— 满了之后新增球在列表 index 0，不在可见窗口 [start, n) 内，直接隐藏。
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
            // 白点帧在贴图最右端、垂直居中：(30,4,2,2)。之前写成 (30,0,2,2) 采到透明行，导致白点一直没显示！
            dots[i].frame(3 * ORB, (ORB - 2) / 2, 2, 2);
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

        // 记录刷新前每个可见球（按稳定 id）所在的格位 x，用于滑动填充动画：
        // 同一个球刷新后换了格位 → 从旧位置滑到新位置；不在旧位置表里的球 → 从左侧滑入。
        Map<Integer, Float> prevPos = new HashMap<>();
        for (int k = 0; k < MAX; k++) {
            OrbButton b = orbs[k];
            if (b.visible && b.orbId >= 0) prevPos.put(b.orbId, b.finalX());
        }

        // SignalOrbs 列表 左→右 = 新→老：index 0 最新。可见 = 末尾最老的 min(n,12) 个：
        //   start = max(0, n - 12)，下标 start..n-1；超过 12 个时更靠前（更新）的球在左侧隐藏不显示，
        //   新球不会顶掉老球。右对齐固定 12 格 bank：占用 slot = firstSlot..11（firstSlot = 12-count），
        //   k=0（可见中最新的）在 firstSlot（左），k=count-1（最老、列表末尾）在 11 格（右边缘）。
        //   n<=12 时全部可见；n>12 时 start=n-12、firstSlot=0。消耗后剩余球右对齐紧凑排列，
        //   隐藏球从左侧进入可见行，在屏球按旧位置向右滑动补位（从左往右填充）。
        int count = Math.min(n, SignalOrbs.MAX_VISIBLE);
        int start = n - count;
        int firstSlot = MAX - count;
        int[] group = SignalOrbs.groups();

        float bankLeft = Math.round(x + Math.max(0f, width - RIGHT_MARGIN - BANK_W));
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = start + k;             // 列表下标（k=0 较新/左，k=count-1 最老/右）
                int id = SignalOrbs.idAt(idx);
                int slot = firstSlot + k;
                int targetX = Math.round(bankLeft + slot * SLOT);
                OrbButton b = orbs[k];
                Float oldX = prevPos.get(id);
                if (oldX == null) {
                    // 新进场的球（新获得，或从左侧隐藏堆补入）：从格位左侧滑入并轻微脉冲
                    b.setOrb(idx, id, SignalOrbs.colorAt(idx), true);
                    b.setSize(ORB, ORB);
                    b.startSlide(-OrbButton.SLIDE_DIST);
                } else {
                    b.setOrb(idx, id, SignalOrbs.colorAt(idx), false);
                    b.setSize(ORB, ORB);
                    // 已在屏上的球换了格位：从旧格位滑到新格位（消耗补位时是向右滑）
                    float delta = oldX - targetX;
                    if (Math.round(delta) != 0) b.startSlide(delta);
                }
                b.setPos(targetX, curY);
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
        // 参考图规则：只有同一组（三连组/二连组）内部没有白点；其余相邻球之间都画白点：
        //  - 组 | 别的球（散球或另一组）→ 白点
        //  - 散球 | 散球（未成组的单球，各自算独立单位）→ 白点
        // 例：[B][BBB][Y][RR][BBB] → B·BBB·Y·RR·BBB（组内无点，边界有点）
        return !(group[a] != -1 && group[a] == group[b]);
    }

    private class OrbButton extends Button {

        private Image icon;
        private int orbIndex = -1;
        private int orbId = -1;
        private float pulse = 0f;
        // 滑动动画（从左往右滑入/补位）：slide 是相对最终格位的水平偏移（负=在格位左侧，0=到位），
        // startSlide(offset) 设定起点并按 SLIDE_SPEED 匀速滑回 0。SLIDE_SPEED 上限/下限用
        // startSlide 里的时长 0.10~0.28s 控制。
        private static final float SLIDE_DIST = 34f;   // 新进场球的起始左偏移（约 3 格）
        private static final float SLIDE_SPEED = 260f; // 参考速度 px/s（时长范围 0.10~0.28s）
        private float slide = 0f;                      // 当前相对格位的偏移（px）
        private float slideRate = 0f;                  // 滑回 0 的速度（px/s）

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
                icon.x = x + slide;   // 按滑动偏移绘制，按钮热区仍在最终格位
                icon.y = y;
            }
        }

        /** 当前最终格位的 x（Component.x 是 protected，外部类通过此方法读取）。 */
        float finalX() {
            return x;
        }

        /** 设定一次水平滑动：从相对格位 offset 处开始均匀滑回 0（负=从左往右滑）。 */
        void startSlide(float offset) {
            slide = offset;
            float abs = Math.abs(offset);
            float dur = Math.max(0.10f, Math.min(0.28f, abs / SLIDE_SPEED));
            slideRate = abs / dur;
        }

        void setOrb(int index, int id, int color, boolean newlyShown) {
            orbIndex = index;
            orbId = id;
            icon.frame(color * ORB, 0, ORB, ORB);
            if (newlyShown) pulse = 0.16f;   // 新进场：轻微放大脉冲（滑动由调用方 startSlide 设定）
        }

        @Override
        public void update() {
            super.update();
            if (pulse > 0f) {
                pulse -= Game.elapsed;
                float s = pulse > 0f ? 1f + 0.35f * (pulse / 0.16f) : 1f;
                icon.scale.set(s);
            }
            if (slide != 0f) {
                float step = slideRate * Game.elapsed;
                if (slide > 0f) slide = Math.max(0f, slide - step);
                else slide = Math.min(0f, slide + step);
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
