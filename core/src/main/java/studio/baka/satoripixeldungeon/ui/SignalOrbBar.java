package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.actors.buffs.SignalBoost;
import studio.baka.satoripixeldungeon.actors.hero.CatherineSet;
import studio.baka.satoripixeldungeon.actors.hero.DarwinSet;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.RedOrbAttack;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;
import studio.baka.satoripixeldungeon.actors.hero.SwordIntent;
import studio.baka.satoripixeldungeon.effects.HeroTipSpark;
import studio.baka.satoripixeldungeon.effects.SignalCrackFx;
import studio.baka.satoripixeldungeon.effects.SignalReadyFx;
import studio.baka.satoripixeldungeon.effects.SignalRedSlashFx;
import studio.baka.satoripixeldungeon.effects.SignalSlashFx;
import studio.baka.satoripixeldungeon.effects.YellowOrbDash;
import studio.baka.satoripixeldungeon.items.weapon.WornShortsword;
import studio.baka.satoripixeldungeon.SPDSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
 *   <li>贴图：signal_orbs.png（42×10：红/蓝/黄/剑意球 10×10 四帧 + 白点帧在 (40,4,2,2)）；
 *       剑意球 = 白色月牙剑气（用户指定），帧索引 3，颜色常量 SignalOrbs.SWORD；
 *       生成脚本 D:\temp\luna-art\make_signal_orbs.py（白点位图在 sheet 第 4~5 行，frame 必须带 y=4）。</li>
 *   <li>核心被动“剑意状态”（详见 SignalOrbs / SwordIntent）：先三消一次蓝球（consumed==3 且 BLUE）→
 *       blueTripleReady；之后任意一次三消（任意颜色 consumed==3）→ SwordIntent.backstep() 后撤 1 格 +
 *       SignalOrbs.enterSwordState()（现有球全转剑意球 + 额外 2 个剑意球；之后普通攻击获得的球也是剑意球）；
 *       点击剑意球 → SwordIntent.attack(consumed) 释放剑气，每个球 200% 伤害，期间霸体（SwordArmor）。</li>
 *   <li>红球额外特效与机制：点击红球（散球/二连/三连）后调用 {@code effects.SignalRedSlashFx.show()}：
 *       在目标敌人处（无可见敌人则自机前方）爆发多方向白色斩击光束 signal_red_beam.png + 白/紫星爆
 *       signal_red_burst.png + 猩红弧斩 signal_red_arc.png + 白/猩红/暗红火花，约 1 秒后消失（weaponLayer）；
 *       并调用 {@code actors.hero.RedOrbAttack.use(consumed)}：按消球数对目标造成 25%/50%/75% 攻击伤害
 *       （基础=hero.damageRoll()），三消额外再造成 75% 并击退目标 2 格（见 RedOrbAttack）。</li>
 *   <li>蓝球额外特效：点击蓝球（散球/二连/三连）后额外调用 {@code effects.SignalCrackFx.show()}：
 *       自机周围地面裂痕（signal_crack.png，shadowLayer）+ 白色粒子（weaponLayer），约 1 秒后消失。</li>
 *   <li>黄球额外特效与位移：点击黄球后调用 {@code effects.SignalSlashFx.show()}：自机周围白色剑气
 *       （扩散白环 + 上下/斜向月牙斩 signal_slash_wave.png + 前方白色星爆 signal_slash_star.png +
 *       残留细弧剑光 signal_slash_streak.png + 白色/冰白火花，纯白不用黄），约 1.1 秒后消失（weaponLayer）；
 *       同时调用 {@code effects.YellowOrbDash.use(consumed)}：向前突击到敌人身后（穿过沿途敌人；身后是墙/
 *       不可站立则与敌人交换位置），过程有自机滑动动画 + 挥剑动画，滑到位后对沿途所有敌人造成
 *       83.33%/166.67%/250% 伤害（按消耗数 1/2/3；原 250/500/750 的三分之一），消耗 1 回合。</li>
 *   <li>点击：{@link OrbButton#onClick()} -> SignalOrbs.consumeAt(index) 返回消耗数量 ->
 *       若点到蓝球则 SignalBoost.activate(hero, 数量)（蓝球强化：1/2/3 级，3 个还给二倍速）。
 *       消耗后剩余球重新右对齐紧凑排列（老的仍在右，隐藏的新球从左侧补入显示）。
 *       点击反馈（粒子 + 光环 + 音效）在 {@link #playClickFeedback}：单球小反馈（同色粒子+小白环+轻音效），
 *       成组点击每颗被消球粒子 + 组中心放射粒子 + 大白环 + 较响音效。</li>
 *   <li>意识套装联动（点击消耗信号球后，于 {@link OrbButton#onClick()} 内调用）：
 *       <ul>
 *         <li>达尔文 2 件套：每次消耗信号球调 {@code DarwinSet.onOrbConsumed(hero, consumed, color)} 叠加/刷新
 *             {@code DarwinBoost}（每层 +3% 额外伤害，最多 5 层，4 回合）；4 件套记录红/蓝/黄标记，
 *             三色集齐释放直径 10 格 200% 伤害冲击波（{@code DarwinSet.onOrbConsumed}）。</li>
 *         <li>凯瑟琳 2 件套：消蓝球（consumed ≥ 3）时调 {@code CatherineSet.onBlueTriple(hero)}，
 *             取 5 格内最近可见敌人施加防御 -20%（8 回合，10 回合冷却）；红/黄/剑意的三消触发见各自类文件。</li>
 *       </ul></li>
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
    private boolean lastUsable = true;   // 上次刷新时是否装备红樱（阿尔法）——用于变灰/恢复
    private float lastAnchorX = -999f;   // 上次布局时背包图标中心 x（手机适配：以背包上方为起点对齐）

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
            // 白点帧在贴图最右端、垂直居中：4 个球帧（红/蓝/黄/剑意球）之后 (40,4,2,2)
            dots[i].frame(4 * ORB, (ORB - 2) / 2, 2, 2);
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
        boolean usable = WornShortsword.isHeld(Dungeon.hero);
        float anchorX = Toolbar.inventoryCenterX();
        if (SignalOrbs.revision() != lastRevision || usable != lastUsable
                || Math.abs(anchorX - lastAnchorX) > 0.5f) {
            lastUsable = usable;
            lastAnchorX = anchorX;
            refresh();
        }
        // 三消蓝球后等待任意三消期间的角色持续特效（雾气 + 橙色竖线火花）：读档/切层/首帧保证存在；
        // 只有装备红樱（阿尔法）时显示；状态结束/换武器由 SignalReadyFx.update 自动移除。
        if (usable && SignalOrbs.isBlueTripleReady()) {
            SignalReadyFx.start();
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

        // 用户 2026-12-28 手机适配：以背包按钮为边界，并且绝不能超出手机屏幕（不同手机 uiCamera 宽度
        // 可能只有 135px 左右，比 12 格 bank 的 142px 还窄，之前会直接跑出屏幕）。
        //   普通布局：bank 右边界 = min(背包按钮右边界 - RIGHT_MARGIN, 屏幕宽 - 2)，向左排；
        //   flipToolbar（背包在左半边）：bank 左边界 = 背包左边界 + RIGHT_MARGIN，向右排（右侧夹到屏幕宽 - 2）。
        // 可用宽度不足 BANK_W 时按比例缩小整排（格距 pitch、球大小 orbSize、白点同步缩放），保证整排都留在屏幕内。
        boolean onLeft = Toolbar.inventoryOnLeft();
        float invRight = Toolbar.inventoryRightX();
        float invLeft = Toolbar.inventoryLeftX();
        float screenW = width > 0f ? width : (camera != null ? camera.width : BANK_W + 4f);
        float leftBound, rightBound;
        if (onLeft && invLeft >= 0f) {
            leftBound = Math.max(2f, invLeft + RIGHT_MARGIN);
            rightBound = screenW - 2f;
        } else if (!onLeft && invRight >= 0f) {
            leftBound = 2f;
            rightBound = Math.min(invRight - RIGHT_MARGIN, screenW - 2f);
        } else {
            leftBound = 2f;
            rightBound = screenW - 2f;
        }
        float avail = rightBound - leftBound;
        if (avail < 60f) {   // 极端布局兜底：直接用屏幕宽度
            leftBound = 2f;
            rightBound = screenW - 2f;
            avail = rightBound - leftBound;
        }
        float scale = Math.min(1f, avail / BANK_W);
        float pitch = SLOT * scale;
        float orbSize = ORB * scale;
        float bankSpan = BANK_W * scale;
        float bankLeft = onLeft ? leftBound : rightBound - bankSpan;
        bankLeft = Math.max(2f, Math.min(bankLeft, Math.max(2f, screenW - 2f - bankSpan)));
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);
        // 未装备红樱（或不是阿尔法）：信号球变灰、不可点击
        boolean usable = WornShortsword.isHeld(Dungeon.hero);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = start + k;             // 列表下标（k=0 较新/左，k=count-1 最老/右）
                int id = SignalOrbs.idAt(idx);
                int slot = firstSlot + k;
                float targetX = bankLeft + slot * pitch;
                OrbButton b = orbs[k];
                Float oldX = prevPos.get(id);
                if (oldX == null) {
                    // 新进场的球（新获得，或从左侧隐藏堆补入）：从格位左侧滑入并轻微脉冲
                    b.setOrb(idx, id, SignalOrbs.colorAt(idx), true);
                    b.setSize(orbSize, orbSize);
                    b.setIconScale(scale);
                    b.startSlide(-OrbButton.SLIDE_DIST * scale);
                } else {
                    b.setOrb(idx, id, SignalOrbs.colorAt(idx), false);
                    b.setSize(orbSize, orbSize);
                    b.setIconScale(scale);
                    // 已在屏上的球换了格位：从旧格位滑到新格位（消耗补位时是向右滑）
                    float delta = oldX - targetX;
                    if (Math.round(delta) != 0) b.startSlide(delta);
                }
                b.setPos(Math.round(targetX * 10f) / 10f, curY);
                b.visible = true;
                b.setUsable(usable);
                if (k < count - 1 && needsDot(group, idx, idx + 1)) {
                    Image d = dots[k];
                    // 白点放在两球之间的空隙中心（随整排缩放）
                    float gapCenter = bankLeft + slot * pitch + orbSize + (pitch - orbSize) / 2f;
                    d.scale.set(scale);
                    d.x = Math.round(gapCenter - (d.width * scale) / 2f);
                    d.y = Math.round(curY + (orbSize - d.height * scale) / 2f);
                    if (usable) d.resetColor(); else d.tint(0x666666, 0.8f);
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

    // ===================== 点击信号球的反馈特效（粒子 + 光环 + 音效） =====================
    // 单球点击（散球）：点所在的 orb 周围爆 8 颗同色/白色小粒子 + 一圈很小的白环 + 轻音效（SND_CLICK+轻 SND_DEWDROP）。
    // 成组点击（二连组/三连组）：组内每颗可见球周围各 5 颗同色粒子 + 组中心 10 颗放射粒子 +
    //   组中心较大的白色扩散光环（三连组更大）+ 较响音效（SND_DEWDROP + SND_EVOKE）。
    // 粒子用 effects.HeroTipSpark（3×3 白色 spark_white.png，颜色用 hardlight 染色），
    // 光环用 orb_ring.png（16×16 白环，脚本 D:\temp\luna-art\make_orb_ring.py）。
    // 所有特效都 add 到 SignalOrbBar 自身（继承 uiCamera，UI 坐标），由 Group.update 自动驱动并在寿命结束后自杀。
    // 要改手感：改 playClickFeedback 里的粒子数量/速度/寿命、RingFx 的时长与 scale，或换音效常量。
    private static final int[][] ORB_PALETTE = {
            {0xFFD6D0, 0xFF6A5E, 0xF03038, 0xC4141C},   // 红球粒子色（浅 → 深）
            {0xD6ECFF, 0x7EB8FF, 0x3E8CFF, 0x1E5AD0},   // 蓝球
            {0xFFF2C0, 0xFFE066, 0xFFC83A, 0xD89A1A},   // 黄球
            {0xFFFFFF, 0xE6F0FF, 0xBFD4F2, 0x8FA8CC},   // 剑意球（白色月牙剑气）
    };

    /**
     * 点击反馈入口：pts 为本次被消耗的可见球 {cx, cy, color}；grouped=是否成组点击；
     * consumed=实际消耗个数(1/2/3)；clickedColor=被点击球的颜色。
     * 音效：三种颜色各有专用音效（均从用户录屏提取、单球 vol 0.85 / 成组 vol 1.0 / pitch 1.0）：
     * 蓝球 {@code Assets.SND_BLUE_ORB}（make_blue_orb_sfx.py）、黄球 {@code Assets.SND_YELLOW_ORB}
     * （make_yellow_orb_sfx.py）、红球 {@code Assets.SND_RED_ORB}（make_red_orb_sfx.py）。
     * 粒子与光环对所有颜色一致。
     */
    void playClickFeedback(List<float[]> pts, boolean grouped, int consumed, int clickedColor) {
        if (pts.isEmpty()) return;
        float sumX = 0f, sumY = 0f;
        for (float[] p : pts) {
            sumX += p[0];
            sumY += p[1];
        }
        float cx = sumX / pts.size();
        float cy = sumY / pts.size();

        if (grouped) {
            boolean triple = consumed >= 3;
            // 组中心扩散光环：三连组更大更久一点
            add(new RingFx(cx, cy, 0xFFFFFF, triple ? 0.30f : 0.24f, 0.45f, triple ? 1.8f : 1.4f));
            // 每颗被消球周围各喷同色粒子
            for (float[] p : pts) {
                spawnOrbSparks(p[0], p[1], (int) p[2], 5, 26f, 66f, 0.18f, 0.30f);
            }
            // 组中心向外放射的一圈亮粒子（白色为主 + 少量三色）
            spawnBurstSparks(cx, cy, 10, 34f, 84f, 0.20f, 0.34f);
            Sample.INSTANCE.play(orbSfx(clickedColor), 1.0f);
        } else {
            // 单球：球周围一圈小粒子 + 很小的白环 + 轻音效
            spawnOrbSparks(cx, cy, (int) pts.get(0)[2], 8, 20f, 56f, 0.16f, 0.28f);
            add(new RingFx(cx, cy, 0xFFFFFF, 0.18f, 0.35f, 0.85f));
            Sample.INSTANCE.play(orbSfx(clickedColor), 0.85f);
        }
    }

    /** 颜色 -> 专用点击音效（红 SND_RED_ORB / 蓝 SND_BLUE_ORB / 黄 SND_YELLOW_ORB；剑意球复用红色音效）。 */
    private static String orbSfx(int color) {
        if (color == SignalOrbs.BLUE) return Assets.SND_BLUE_ORB;
        if (color == SignalOrbs.YELLOW) return Assets.SND_YELLOW_ORB;
        return Assets.SND_RED_ORB;
    }

    /** 在一颗球周围喷 count 颗同色系粒子（每 4 颗里有 1 颗纯白）。 */
    private void spawnOrbSparks(float cx, float cy, int color, int count,
                                float minSp, float maxSp, float minLife, float maxLife) {
        int[] pal = ORB_PALETTE[Math.max(0, Math.min(3, color))];
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.45f, 0.45f));
            float sp = Random.Float(minSp, maxSp);
            int col = (i % 4 == 0) ? 0xFFFFFF : pal[Random.Int(pal.length)];
            // 稍微向上偏一点（-8）让粒子像被“弹”出来，而不是纯平面扩散
            add(new HeroTipSpark(cx + Random.Float(-3f, 3f), cy + Random.Float(-3f, 3f),
                    (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp - 8f,
                    Random.Float(minLife, maxLife), col));
        }
    }

    /** 组中心的放射粒子：一半白色/暖白，一半随机三色。 */
    private void spawnBurstSparks(float cx, float cy, int count,
                                  float minSp, float maxSp, float minLife, float maxLife) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.4f, 0.4f));
            float sp = Random.Float(minSp, maxSp);
            int col;
            if (i % 2 == 0) {
                col = (i % 4 == 0) ? 0xFFFFFF : 0xFFF2D0;
            } else {
                int[] pal = ORB_PALETTE[Random.Int(4)];
                col = pal[Random.Int(pal.length)];
            }
            add(new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-3f, 3f),
                    (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp - 10f,
                    Random.Float(minLife, maxLife), col));
        }
    }

    /** 点击光环：从 startScale 扩散到 endScale 并淡出（orb_ring.png 白环，默认白色）。 */
    private static class RingFx extends Image {
        private final float dur;
        private final float s0, s1;
        private float life = 0f;

        RingFx(float cx, float cy, int color, float dur, float s0, float s1) {
            super("orb_ring.png");
            if (color != 0xFFFFFF) hardlight(color);
            origin.set(width / 2f, height / 2f);
            x = cx - width / 2f;
            y = cy - height / 2f;
            this.dur = dur;
            this.s0 = s0;
            this.s1 = s1;
            scale.set(s0);
        }

        @Override
        public void update() {
            super.update();
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float s = s0 + (s1 - s0) * p;
            scale.set(s);
            alpha(1f - p * p);
        }
    }

    private class OrbButton extends Button {

        private Image icon;
        private int orbIndex = -1;
        private int orbId = -1;
        private float pulse = 0f;
        private boolean usable = true;
        private float iconScale = 1f;   // 窄屏整排缩放（跟随 bank scale）

        /** 未装备红樱时图标变灰（可点击性由 onClick 与热区外层统一拦住）。 */
        void setUsable(boolean u) {
            usable = u;
            if (icon == null) return;
            if (u) icon.resetColor(); else icon.tint(0x4A4A4A, 0.85f);
        }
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
                // origin = 球中心 (ORB/2, ORB/2)，scale 后视觉左上角 = icon.x + ORB/2*(1-scale)；
                // 减去该偏移让缩放后的图标与按钮/格位左上角对齐
                float off = -(ORB / 2f) * (1f - iconScale);
                icon.x = x + slide + off;   // 按滑动偏移绘制，按钮热区仍在最终格位
                icon.y = y + off;
            }
        }

        /** 窄屏缩放：球图标按比例缩小（格距/热区同步由 bank 缩放）。 */
        void setIconScale(float s) {
            iconScale = s;
            if (icon != null) icon.scale.set(s);
            layout();
        }

        /** 当前最终格位的 x（Component.x 是 protected，外部类通过此方法读取）。 */
        float finalX() {
            return x;
        }

        /** 球心 UI 坐标（用于点击反馈的粒子/光环定位）。 */
        float orbCenterX() {
            return x + (width > 0f ? width : ORB) / 2f;
        }

        float orbCenterY() {
            return y + (height > 0f ? height : ORB) / 2f;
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
                icon.scale.set(s * iconScale);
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
            // 消耗信号球都要占用回合：英雄未就绪（正在行动/动画/敌方回合）时点击无效，避免“免费”消耗
            Hero hero = Dungeon.hero;
            if (hero == null || !hero.isAlive() || !hero.ready) return;
            // 只有阿尔法持有红樱时才能触发三消：换成别的武器后信号球变灰不可点
            if (!WornShortsword.isHeld(hero)) return;
            int color = SignalOrbs.colorAt(orbIndex);
            int[] group = SignalOrbs.groups();
            boolean grouped = group[orbIndex] != -1;

            // 消耗前先记下本次会被消掉的“可见球”位置与颜色，用于点击反馈（隐藏球不在屏上不参与特效）
            List<float[]> pts = new ArrayList<>();
            if (grouped) {
                int gid = group[orbIndex];
                for (int k = 0; k < MAX; k++) {
                    OrbButton b = orbs[k];
                    if (!b.visible || b.orbIndex < 0 || b.orbIndex >= group.length) continue;
                    if (group[b.orbIndex] == gid) {
                        pts.add(new float[]{b.orbCenterX(), b.orbCenterY(), SignalOrbs.colorAt(b.orbIndex)});
                    }
                }
            } else {
                pts.add(new float[]{orbCenterX(), orbCenterY(), color});
            }

            int consumed = SignalOrbs.consumeAt(orbIndex);
            // 用户 2026-12-29：阿尔法大招能量——每消除 1 个信号球 +1 点能量（上限 60）；
            // 库莉珂 2 件套消球额外 +20% 能量（Hero.addOrbEnergy 内部判断套装并乘 1.2）
            if (consumed > 0 && hero.heroClass == HeroClass.WARRIOR) hero.addOrbEnergy(consumed);
            // 红樱升阶 1 阶效果①：消除信号球时每颗累积 1 层剑意（上限 10 层，每层伤害 +2%）
            WornShortsword hy = WornShortsword.equipped(hero);
            if (hy != null && hy.ascension >= 1) hy.addOrbStacks(consumed);

            // 达尔文套装（用户 2026-12-28）：2 件套消球叠额外伤害加成；4 件套记录红/蓝/黄三色，
            // 集齐后以角色为中心释放直径 10 格冲击波（200% 伤害）并刷新标记（见 actors.hero.DarwinSet）
            DarwinSet.onOrbConsumed(hero, consumed, color);

            // 凯瑟琳 2 件套（用户 2026-12-28）：3 消技能降低目标 20% 防御 8 回合（10 回合冷却）。
            // 红/黄/剑意 3 消在各自攻击类（RedOrbAttack / YellowOrbDash / SwordIntent）结算伤害前对命中目标调用
            // CatherineSet.tryDefenseDown；蓝球 3 消无直接目标，这里取 5 格内最近可见敌人作为破防目标。
            if (consumed >= 3 && color == SignalOrbs.BLUE) CatherineSet.onBlueTriple(hero);

            // 核心被动“剑意状态”（用户需求，数据状态见 SignalOrbs，战斗见 SwordIntent）：
            // 1) 先三消一次蓝色信号球（consumed==3 且 color==BLUE）→ blueTripleReady=true；
            // 2) 之后任意一次三消（任意颜色、consumed==3，包括再次蓝色三消）→ 后撤 + 进入剑意状态：
            //    现有全部信号球转化为剑意球 + 额外 2 个剑意球；之后普通攻击获得的球也都是剑意球；
            // 3) 剑意状态持续 6 回合（SwordState Buff），期间不再重复触发；蓝三消就绪特效由 SignalReadyFx 负责。
            boolean swordTrigger = consumed >= 3 && !SignalOrbs.isSwordState() && SignalOrbs.isBlueTripleReady();
            if (consumed >= 3 && color == SignalOrbs.BLUE && !SignalOrbs.isSwordState()) {
                SignalOrbs.setBlueTripleReady(true);
                // 三消蓝球后：角色身边持续雾气 + 红色竖线火花，直到下一次任意三消触发剑意状态解除
                SignalReadyFx.start();
            }
            boolean deferredTurn = false;
            if (swordTrigger) {
                SignalOrbs.enterSwordState();
                // 进入剑意状态：立即解除身上的雾气/红色火花持续特效
                SignalReadyFx.stop();
                // 后撤 1 格（0.18s 滑动）；失败（墙/被占/越界）则原地进入剑意状态，回合仍由下方延迟结算
                deferredTurn = SwordIntent.backstep();
                refresh();
            }

            // 蓝球：消耗数 1/2/3 -> SignalBoost 等级；3 个额外给 Adrenaline（见 SignalBoost.activate）
            if (color == SignalOrbs.BLUE) SignalBoost.activate(Dungeon.hero, consumed);
            refresh();
            // 点击反馈：单球 / 成组各自的粒子 + 光环 + 音效（三色各用专用音效）
            playClickFeedback(pts, grouped, consumed, color);
            // 红球：攻击特效（目标敌人处多段斩击，约 1 秒，见 effects.SignalRedSlashFx）+ 伤害/击飞机制
            // （按消球数 25%/50%/75% 攻击伤害；三消额外 75% 并击飞目标，见 actors.hero.RedOrbAttack）
            if (color == SignalOrbs.RED) {
                SignalRedSlashFx.show();
                RedOrbAttack.use(consumed);
            }
            // 蓝球额外特效：自机周围地面裂痕 + 白色粒子，1 秒后消失（见 effects.SignalCrackFx）
            if (color == SignalOrbs.BLUE) SignalCrackFx.show();
            // 黄球额外特效：自机周围白色剑气（扩散环 + 月牙斩 + 星爆 + 残留剑光 + 火花），约 1.1 秒（见 effects.SignalSlashFx）
            if (color == SignalOrbs.YELLOW) {
                SignalSlashFx.show();
                // 黄球位移：瞬身到敌人身后；身后是墙则与敌人交换位置；全程滑动 + 挥剑动画（见 effects.YellowOrbDash）
                // 启动成功时回合消耗由 YellowOrbDash 在滑到位后结算，避免这里重复扣回合
                deferredTurn = YellowOrbDash.use(consumed) || deferredTurn;
            }
            // 剑意球：释放剑气攻击目标（范围 5 格内最近可见敌人），每个球 200% 伤害，释放期间霸体（见 SwordIntent）
            if (color == SignalOrbs.SWORD) {
                SwordIntent.attack(consumed);
            }
            // 消耗信号球占用 1 回合（所有颜色都一样）。
            // 红/蓝/无位移黄球：先在 0.18s 内 hero.busy() 硬直（与黄球瞬身最短时长一致，期间不可操作），
            // 再由 TurnDelay 调 hero.spendAndNext(1f) 结算回合；黄球瞬身由 YellowOrbDash 滑到位后结算。
            // 之前红/蓝在位图点击的同一帧立刻 spendAndNext，英雄在下一帧就重新 ready，看起来像没占回合。
            if (!deferredTurn) {
                spendTurnAfterDelay(hero, TURN_SETTLE_DELAY);
            }
        }
    }

    /** 非黄球瞬身点击后到正式结算回合之间的硬直（秒）；期间 hero.ready=false，点击信号球/操作无效。 */
    private static final float TURN_SETTLE_DELAY = 0.18f;

    /** 让英雄短暂 busy，delay 秒后在渲染线程调用 hero.spendAndNext(1f) 结算 1 回合。 */
    private static void spendTurnAfterDelay(Hero hero, float delay) {
        hero.busy();   // ready=false：硬直期间不可再操作/再点信号球
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(new TurnDelay(hero, delay));
        } else {
            hero.spendAndNext(1f);
        }
    }

    /** 定时器（Visual 子类）：delay 秒后结算 1 回合；不显示任何东西（0x0 大小）。 */
    private static class TurnDelay extends Visual {
        private final Hero hero;
        private final float delay;
        private float passed = 0f;

        TurnDelay(Hero hero, float delay) {
            super(0, 0, 0, 0);
            this.hero = hero;
            this.delay = delay;
        }

        @Override
        public void update() {
            super.update();
            passed += Game.elapsed;
            if (passed < delay) return;
            killAndErase();
            if (hero != null && hero.isAlive()) {
                hero.spendAndNext(1f);
            }
        }
    }
}
