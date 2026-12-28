package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.SwordState;
import studio.baka.satoripixeldungeon.items.weapon.WornShortsword;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * 第一角色阿尔法（WARRIOR）的“信号球”数据层（红 / 蓝 / 黄三色 + 剑意状态后的剑意球 SWORD=3）。
 * UI 在 {@code ui.SignalOrbBar}，蓝色信号球的战斗收益在 {@code actors.buffs.SignalBoost}，
 * 核心被动“剑意状态”的战斗部分在 {@code actors.hero.SwordIntent} / {@code actors.buffs.SwordArmor}：
 * 三消蓝球（blueTripleReady）后再任意三消 → enterSwordState() 全部转剑意球 + 2 个剑意球，
 * 此后 gainRandom/gain 获得的球固定为 SWORD；点击剑意球释放 200% 剑气并短暂霸体。
 *
 * <p>【规则（改之前先看，当前版本以代码为准）】
 * <ul>
 *   <li>获取：阿尔法攻击<b>命中</b>敌人时随机获得 1 个球（各 1/3 概率）：
 *       近战 {@code Hero.onAttackComplete}、投掷 {@code Hero.shoot}、法杖伤害 {@code Char.damage}；
 *       被闪避不获得。见 {@link #gainRandom()}。</li>
 *   <li>存储：列表按显示顺序“左→右”存放：<b>新球在左（index 0），老球在右（末尾）</b>；新球
 *       {@code ORBS.add(0, color)} 插到最左，最多 {@link #MAX_ORBS}=20 个（满了不再获得）。
 *       <b>新球不顶掉老球</b>：屏幕右侧固定 12 格显示最老的 {@link #MAX_VISIBLE}=12 个
 *       （列表末尾 n-count..n-1；最老球贴右边缘）；超出 12 个的新球（列表 0..n-13）只是<b>堆在左边
 *       隐藏不显示</b>（最多隐藏 8 个）。在可见行消耗球后，隐藏的新球从最左格<b>从左往右滑动填充</b>
 *       （见 SignalOrbBar：按球 id 记录上一帧位置，移动/入场时播放向右滑动）。
 *       {@link #idAt(int)} 是球的稳定 id（仅运行时，用于 UI 滑动动画定位；存档只存颜色）。</li>
 *   <li>分组：看的是<b>位置上相邻连在一起的同色球</b>（不相邻的同色球不归为一组），并且<b>从右往左</b>判定：
 *       从最右(最老)的球开始往左扫描，遇到连续同色的一段，从该段<b>右端</b>起每 3 个成一组（三连组）；
 *       三连取完后这段左边若还剩 2 个同色相邻球 → 这 2 个也算一组（二连组）；只剩 1 个则不成组。
 *       例（左→右）：RRR = 三连组；RR = 二连组；RRRR = 三连组 + 左侧 1 散球；RRRRR = 右侧三连组 +
 *       左侧二连组；RRRRRR = 右侧三连组 + 左侧三连组；R B R B R = 各自散球，无组、无白点。
 *       见 {@link #groups()}（返回每个球所属组号，-1=未成组）。</li>
 *   <li>白点：同组球之间没有白点；一组的<b>左/右边界</b>若还有下一颗非同组的球（或另一组），就在边界处画
 *       小白点（从右往左判定，UI {@code needsDot}：组号不同且至少一方成组）。</li>
 *   <li>点击消耗（见 {@link #consumeAt(int)}）：
 *       <ul>
 *         <li>点到成组的球 → 整组一起消掉（三连组消 3 个、二连组消 2 个）；</li>
 *         <li>点到未成组的散球（红/蓝/黄任意色）→ 只消掉该球（1 个）。蓝球单击消耗数因此仍为 1/2/3
 *             （三连 3 / 二连 2 / 单球 1），返回消耗数供 SignalBoost 定强化等级；</li>
 *       </ul>
 *       消除后剩余球保持原顺序紧凑排列（右对齐、最老的在右边缘）。</li>
 *   <li>效果：蓝球消耗后由 SignalOrbBar 调 {@code SignalBoost.activate(hero, 消耗数)}：
 *       5 回合强化（等级=1/2/3），每次近战命中额外 2 次 tier 点伤害；一次消 3 个时额外获得
 *       {@code Adrenaline}（二倍速）5 回合。红/黄球当前只有消除、无战斗效果。</li>
 *   <li>持久化：存档键 {@link #KEY}（int[] 颜色序列），Dungeon.saveGame/loadGame 调用 store/restore；
 *       {@code Dungeon.init()} 里 {@link #reset()}。每次变化 {@link #revision()}++，UI 轮询它刷新。</li>
 * </ul>
 *
 * <p>【怎么改】上限改 MAX_ORBS/MAX_VISIBLE；获得概率/颜色改 gainRandom；
 * 分组规则改 groups()；点击消耗规则改 consumeAt()；蓝球效果改 SignalBoost 或在 SignalOrbBar.onClick 里加分支。
 */
public class SignalOrbs {

    public static final int RED = 0;
    public static final int BLUE = 1;
    public static final int YELLOW = 2;
    /** 剑意球（核心被动“三消蓝球 + 任意三消”进入剑意状态后的特殊球；图标帧索引 3）。 */
    public static final int SWORD = 3;

    public static final int MAX_ORBS = 20;
    public static final int MAX_VISIBLE = 12;

    private static final String KEY = "signal_orbs";
    private static final String KEY_SWORD_STATE = "sword_state";
    private static final String KEY_BLUE_TRIPLE_READY = "blue_triple_ready";

    // 核心被动状态（随存档保存）：
    //  blueTripleReady: 已经三消过 3 个蓝球，等待“再一次任意三消（消 3 个同色球）”触发剑意状态
    //  swordState: 正在剑意状态中（duration = SwordState.DURATION = 6 回合，计时由 hero 身上的 SwordState Buff 驱动，
    //  到期 detach 时调 exitSwordState()）：所有现有球转成剑意球(SWORD)，之后普通攻击获得的球也都是剑意球
    private static boolean blueTripleReady = false;
    private static boolean swordState = false;

    // 显示顺序 左 -> 右 = 新 -> 老：index 0 是最新球（最左；超出 12 个时在左侧隐藏），
    // 末尾是最老球（最右，贴屏幕右边缘）。可见的是末尾 12 个。
    private static final ArrayList<Integer> ORBS = new ArrayList<>();
    // 与 ORBS 一一对应的稳定 id（运行时用，帮助 SignalOrbBar 在刷新后把球移动到新格位时做滑动动画）
    private static final ArrayList<Integer> IDS = new ArrayList<>();
    private static int nextId = 0;
    // incremented on every change so SignalOrbBar can cheaply detect when to rebuild its layout
    private static int revision = 0;

    public static int size() {
        return ORBS.size();
    }

    public static int colorAt(int index) {
        return ORBS.get(index);
    }

    /** 运行时稳定 id（新增/读档时分配；不存档），用于 UI 识别“同一个球换了格位”。 */
    public static int idAt(int index) {
        return IDS.get(index);
    }

    public static int revision() {
        return revision;
    }

    public static void reset() {
        ORBS.clear();
        IDS.clear();
        nextId = 0;
        blueTripleReady = false;
        swordState = false;
        revision++;
    }

    public static boolean isSwordState() {
        return swordState;
    }

    public static boolean isBlueTripleReady() {
        return blueTripleReady;
    }

    public static void setBlueTripleReady(boolean ready) {
        if (blueTripleReady != ready) {
            blueTripleReady = ready;
            revision++;
        }
    }

    /**
     * 进入剑意状态（核心被动触发时由 SignalOrbBar 调用）：
     * 现有全部信号球转化为剑意球（SWORD），并在最左端额外获得 2 个剑意球（受 MAX_ORBS=20 上限约束）；
     * 清除 blueTripleReady，置 swordState=true，并给英雄挂 6 回合的 SwordState Buff（到期自动结束）。
     * 进入后 gainRandom/gain 获得的球也都是剑意球。
     */
    public static void enterSwordState() {
        swordState = true;
        blueTripleReady = false;
        // 剑意状态持续 6 回合（计时 Buff：到期 detach() 会调 exitSwordState()）；
        // 专精「月华·刀光剑意」(SWORD_INTENT) 延长到 9 回合（×1.5）
        if (Dungeon.hero != null) {
            float dur = SwordState.DURATION;
            if (Dungeon.hero.subClass == HeroSubClass.SWORD_INTENT) dur *= 1.5f;
            Buff.prolong(Dungeon.hero, SwordState.class, dur);
        }
        // 现有全部信号球转化为剑意球（保留各自的稳定 id，UI 只换图标不重排/不触发滑动）
        for (int i = 0; i < ORBS.size(); i++) {
            ORBS.set(i, SWORD);
        }
        // 额外获得 2 个剑意球；红樱升阶 2 阶效果②：进入剑气状态额外再 +1 个剑意球（共 3 个）
        int extraOrbs = 2;
        WornShortsword hy = WornShortsword.equipped(Dungeon.hero);
        if (hy != null && hy.ascension >= 2) extraOrbs += 1;
        // （新球插最左；满 20 个则不再增加）
        for (int i = 0; i < extraOrbs; i++) {
            if (ORBS.size() < MAX_ORBS) {
                ORBS.add(0, SWORD);
                IDS.add(0, nextId++);
            }
        }
        revision++;
    }

    /**
     * 结束剑意状态（SwordState Buff 到期 detach 时调用，用户需求：持续 6 回合后结束）：
     * 剩余剑意球还原为随机普通球（红/蓝/黄各 1/3，保留各自稳定 id），blueTripleReady 清零，
     * 需要重新“三消蓝球 + 任意三消”才能再次进入。非剑意状态时调用无副作用。
     */
    public static void exitSwordState() {
        if (!swordState) return;
        swordState = false;
        blueTripleReady = false;
        for (int i = 0; i < ORBS.size(); i++) {
            if (ORBS.get(i) == SWORD) ORBS.set(i, Random.Int(3));
        }
        revision++;
    }

    /** 新球插入最左端（index 0，新球在左、老球在右；满 12 显示时新球进左侧隐藏堆，不顶掉老球）；满了返回 -1。
     *  剑意状态下获得的球固定为剑意球（SWORD）。 */
    public static int gainRandom() {
        // 只有阿尔法装备红樱时才会触发三消机制并获得信号球；换别的武器不加新球（旧球保留但变灰不可点）
        if (!WornShortsword.isHeld(Dungeon.hero)) return -1;
        if (ORBS.size() >= MAX_ORBS) return -1;
        int color = swordState ? SWORD : Random.Int(3);
        ORBS.add(0, color);
        IDS.add(0, nextId++);
        revision++;
        return color;
    }

    public static void gain(int color) {
        if (!WornShortsword.isHeld(Dungeon.hero)) return;
        if (ORBS.size() >= MAX_ORBS) return;
        int c = swordState ? SWORD : Math.max(RED, Math.min(YELLOW, color));
        ORBS.add(0, c);
        IDS.add(0, nextId++);
        revision++;
    }

    /**
     * Group id for each stored orb (left -> right，即新 -> 老), or -1 when the orb is not part of
     * any group. Grouping is over <b>adjacent runs of the same colour</b> (same colour but
     * separated by another colour does NOT join a group) and is decided <b>right-to-left</b>:
     * scan from the right end; for each contiguous same-colour run, take triples of 3 from the
     * run's RIGHT end (oldest side) first; if 2 adjacent same-colour orbs remain on the left end
     * of that run, they form a pair group (二连组); a single leftover stays ungrouped (-1).
     *
     * <p>例（左→右）：RRR=三连组；RR=二连组；RRRR=三连组(右3)+左1散球；RRRRR=三连组(右3)+二连组(左2)；
     * RRRRRR=右三连组+左三连组；R B R B R=全散球无组。UI 据此在组的左/右边界（与下一颗非同组球之间）
     * 画白色小点，同组内与散球之间不画点。
     */
    public static int[] groups() {
        int n = ORBS.size();
        int[] group = new int[n];
        Arrays.fill(group, -1);
        int gid = 0;
        int i = n - 1;                       // 从右(末尾=最老)往左扫描
        while (i >= 0) {
            int color = ORBS.get(i);
            int left = i;
            while (left >= 0 && ORBS.get(left) == color) left--;   // 连续同色段 = (left, i]
            int p = i;                                            // 从该段右端起每 3 个一组
            while (p - left >= 3) {
                group[p] = group[p - 1] = group[p - 2] = gid++;
                p -= 3;
            }
            if (p - left == 2) {                                  // 段左端若还剩 2 个相邻同色球 -> 二连组
                group[p] = group[p - 1] = gid++;
            }
            i = left;
        }
        return group;
    }

    /**
     * Click on the orb at list index. A grouped orb removes its whole group: 3 for a triple
     * (三连组) or 2 for a pair (二连组，相邻的两个同色球). Any ungrouped orb (any colour,
     * including blue) removes just itself (1). Because pairs are groups, a blue click consumes
     * 1/2/3 orbs (lone=1, pair=2, triple=3).
     *
     * @return number of orbs removed (0 for an invalid index) —— 蓝球用它作为 SignalBoost 的强化等级
     */
    public static int consumeAt(int index) {
        if (index < 0 || index >= ORBS.size()) return 0;
        int[] group = groups();
        if (group[index] != -1) {
            // 成组：消掉该组全部成员（三连组 3 个 / 二连组 2 个；颜色必然相同且相邻）
            int gid = group[index];
            int removed = 0;
            for (int k = ORBS.size() - 1; k >= 0; k--) {
                if (group[k] == gid) {
                    ORBS.remove(k);
                    IDS.remove(k);
                    removed++;
                }
            }
            revision++;
            return removed;
        }
        // 散球：只消掉被点击的这一颗（蓝球单击消耗 1 个 -> SignalBoost 1 级）
        ORBS.remove(index);
        IDS.remove(index);
        revision++;
        return 1;
    }

    /** 调试修改器：无条件塞入一颗球（绕过装备红樱限制，不触发随机/其他逻辑），满 20 个则忽略。 */
    public static void debugAdd(int color) {
        if (ORBS.size() >= MAX_ORBS) return;
        int c = Math.max(RED, Math.min(SWORD, color));
        ORBS.add(0, c);
        IDS.add(0, nextId++);
        revision++;
    }

    /** 调试修改器：清空信号球（保留剑意状态/蓝三消就绪标志）。 */
    public static void debugClear() {
        ORBS.clear();
        IDS.clear();
        revision++;
    }

    public static void store(Bundle bundle) {
        int[] arr = new int[ORBS.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = ORBS.get(i);
        bundle.put(KEY, arr);
        bundle.put(KEY_SWORD_STATE, swordState);
        bundle.put(KEY_BLUE_TRIPLE_READY, blueTripleReady);
    }

    public static void restore(Bundle bundle) {
        ORBS.clear();
        IDS.clear();
        nextId = 0;
        swordState = bundle.contains(KEY_SWORD_STATE) && bundle.getBoolean(KEY_SWORD_STATE);
        blueTripleReady = bundle.contains(KEY_BLUE_TRIPLE_READY) && bundle.getBoolean(KEY_BLUE_TRIPLE_READY);
        int[] arr = bundle.getIntArray(KEY);
        if (arr != null) {
            for (int v : arr) {
                if (v >= RED && v <= SWORD && ORBS.size() < MAX_ORBS) {
                    ORBS.add(v);
                    IDS.add(nextId++);
                }
            }
        }
        revision++;
    }
}
