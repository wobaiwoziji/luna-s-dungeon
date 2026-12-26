package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * 第一角色阿尔法（WARRIOR）的“信号球”数据层（红 / 蓝 / 黄三色）。
 * UI 在 {@code ui.SignalOrbBar}，蓝色信号球的战斗收益在 {@code actors.buffs.SignalBoost}。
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
 *   <li>分组：<b>按颜色</b>，不要求位置相邻；<b>从右往左</b>扫描，每种颜色每 3 个成一组。
 *       例如 6 个同色球 = 两组（每组 3 个）；4~5 个同色 = 一组 + 左侧余下 1~2 个不成组。
 *       见 {@link #groups()}（返回每个球所属组号，-1=未成组）。</li>
 *   <li>点击消耗（见 {@link #consumeAt(int)}）：
 *       <ul>
 *         <li>点到成组的球 → 整组 3 个一起消掉；</li>
 *         <li>点到未成组的蓝球 → 一次消掉全部未成组蓝球（按分组规则只能有 1 或 2 个），所以单击蓝球
 *             消耗数是 1/2/3；返回消耗数供 SignalBoost 定强化等级；</li>
 *         <li>点到未成组的红/黄球 → 只消掉该球。</li>
 *       </ul>
 *       消除后剩余球保持原顺序紧凑排列（靠左对齐）。</li>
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

    public static final int MAX_ORBS = 20;
    public static final int MAX_VISIBLE = 12;

    private static final String KEY = "signal_orbs";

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
        revision++;
    }

    /** 新球插入最左端（index 0，新球在左、老球在右；满 12 显示时新球进左侧隐藏堆，不顶掉老球）；满了返回 -1。 */
    public static int gainRandom() {
        if (ORBS.size() >= MAX_ORBS) return -1;
        int color = Random.Int(3);
        ORBS.add(0, color);
        IDS.add(0, nextId++);
        revision++;
        return color;
    }

    public static void gain(int color) {
        if (ORBS.size() >= MAX_ORBS) return;
        ORBS.add(0, Math.max(RED, Math.min(YELLOW, color)));
        IDS.add(0, nextId++);
        revision++;
    }

    /**
     * Group id for each stored orb (left -> right，即新 -> 老), or -1 when the orb is not part of
     * a complete triple. "Same" means the same colour: scanning right-to-left (老 -> 新), every 3
     * orbs of one colour form a group (they need not be adjacent); the rightmost (oldest) 3 of
     * that colour go first, then the next 3, and so on. 6 same-colour orbs therefore yield two
     * groups of 3.
     *
     * <p>实现：从右(末尾=最老)往左扫，每种颜色用 pending 缓存已遇到的前两个位置，第 3 个到来时三者
     * 归入同一递增的 group id；剩余 1~2 个保持 -1。UI 据此在“组与非同组球”之间画白色小点。
     */
    public static int[] groups() {
        int n = ORBS.size();
        int[] group = new int[n];
        Arrays.fill(group, -1);
        int[][] pending = new int[3][2];
        int[] count = new int[3];
        int gid = 0;
        for (int i = n - 1; i >= 0; i--) {
            int color = ORBS.get(i);
            if (count[color] < 2) {
                pending[color][count[color]++] = i;
            } else {
                group[pending[color][0]] = group[pending[color][1]] = group[i] = gid++;
                count[color] = 0;
            }
        }
        return group;
    }

    /**
     * Click on the orb at list index. A grouped orb removes its whole triple (3). An ungrouped
     * blue orb removes every ungrouped blue orb (1 or 2), so a single click can consume 1/2/3
     * blue orbs; any other ungrouped orb removes just itself.
     *
     * @return number of orbs removed (0 for an invalid index) —— 蓝球用它作为 SignalBoost 的强化等级
     */
    public static int consumeAt(int index) {
        if (index < 0 || index >= ORBS.size()) return 0;
        int color = ORBS.get(index);
        int[] group = groups();
        if (group[index] != -1) {
            // 成组：消掉该组全部 3 个（颜色必然相同）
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
        if (color == BLUE) {
            // 未成组的蓝球：一次清空所有未成组蓝球（1 或 2 个），单击蓝球总计可消耗 1/2/3 个
            int removed = 0;
            for (int k = ORBS.size() - 1; k >= 0; k--) {
                if (group[k] == -1 && ORBS.get(k) == BLUE) {
                    ORBS.remove(k);
                    IDS.remove(k);
                    removed++;
                }
            }
            revision++;
            return removed;
        }
        ORBS.remove(index);
        IDS.remove(index);
        revision++;
        return 1;
    }

    public static void store(Bundle bundle) {
        int[] arr = new int[ORBS.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = ORBS.get(i);
        bundle.put(KEY, arr);
    }

    public static void restore(Bundle bundle) {
        ORBS.clear();
        IDS.clear();
        nextId = 0;
        int[] arr = bundle.getIntArray(KEY);
        if (arr != null) {
            for (int v : arr) {
                if (v >= RED && v <= YELLOW && ORBS.size() < MAX_ORBS) {
                    ORBS.add(v);
                    IDS.add(nextId++);
                }
            }
        }
        revision++;
    }
}
