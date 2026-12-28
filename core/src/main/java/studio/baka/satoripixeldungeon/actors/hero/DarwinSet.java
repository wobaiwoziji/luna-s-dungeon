package studio.baka.satoripixeldungeon.actors.hero;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.buffs.DarwinBoost;
import studio.baka.satoripixeldungeon.actors.buffs.DarwinMarks;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.DarwinShockwaveFx;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.utils.GLog;

import java.util.ArrayList;

/**
 * 「达尔文」套装的战斗逻辑（用户 2026-12-28）。
 *
 * <p>【规则】
 * <ul>
 *   <li>2 件套：每消除 1 个信号球，额外伤害加成提升 3%，持续 4 回合，最多叠加 5 层，
 *       重复触发刷新持续时间 → {@link DarwinBoost#onOrbsConsumed(Hero, int)}（消球数 = 叠加层数），
 *       Hero.damageRoll() 中乘算 1 + 0.03 * stacks。</li>
 *   <li>4 件套：消除某一颜色（红/蓝/黄）信号球时添加该颜色的记录标记（{@link DarwinMarks}），
 *       3 种颜色都被记录后，以角色为中心释放一次直径 {@link #SHOCKWAVE_RADIUS}*2=10 格的大范围冲击波，
 *       对范围内可见敌人造成 {@link #SHOCKWAVE_PCT}=200% 攻击伤害（以 hero.damageRoll() 为基数），
 *       并清空（刷新）记录标记，等待下一轮三色收集。</li>
 * </ul>
 *
 * <p>入口：{@code SignalOrbBar.OrbButton.onClick()} 消耗信号球后调用
 * {@link #onOrbConsumed(Hero, int, int)}。冲击波数值改 SHOCKWAVE_PCT；范围改 SHOCKWAVE_RADIUS；
 * 视觉在 {@link DarwinShockwaveFx}。
 */
public class DarwinSet {

    /** 冲击波半径（格）：直径 10 格。 */
    public static final int SHOCKWAVE_RADIUS = 5;
    /** 冲击波伤害：200% 攻击伤害。 */
    public static final float SHOCKWAVE_PCT = 2.0f;

    /** 信号球被消耗后调用（consumed=本次消除的球数，color=SignalOrbs 颜色）。 */
    public static void onOrbConsumed(Hero hero, int consumed, int color) {
        if (hero == null || consumed <= 0) return;
        int count = Memory.darwinCount(hero);
        if (count < 2) return;

        // 2 件套：每消 1 球 +3% 额外伤害，4 回合，最多 5 层，重复触发刷新
        DarwinBoost.onOrbsConsumed(hero, consumed);

        if (count < 4) return;
        // 4 件套：仅红/蓝/黄三色记录标记（剑意球不计）
        int bit = DarwinMarks.bitForOrbColor(color);
        if (bit == 0) return;
        DarwinMarks marks = DarwinMarks.get(hero);
        if (marks == null) return;
        marks.add(bit);
        if (!marks.isComplete()) return;
        marks.clearMarks();
        releaseShockwave(hero);
    }

    /** 以角色为中心释放直径 10 格冲击波：对范围（切比雪夫距离 ≤ 5）内可见存活敌人造成 200% 伤害。 */
    public static void releaseShockwave(Hero hero) {
        if (hero == null || Dungeon.level == null) return;
        DarwinShockwaveFx.show();

        int base = Math.max(0, hero.damageRoll());
        int dmg = base <= 0 ? 0 : Math.max(1, Math.round(base * SHOCKWAVE_PCT));
        for (Mob mob : new ArrayList<>(Dungeon.level.mobs)) {
            if (mob == null || !mob.isAlive()) continue;
            if (Dungeon.level.distance(hero.pos, mob.pos) > SHOCKWAVE_RADIUS) continue;
            if (!Dungeon.level.heroFOV[mob.pos]) continue;
            mob.damage(dmg, hero);
            if (mob.sprite != null) mob.sprite.flash();
        }
        GLog.p("达尔文 4 件套：三色集齐，释放冲击波（200% 伤害）！");
    }
}
