package studio.baka.satoripixeldungeon.actors.hero;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SignalRedSlashFx;
import studio.baka.satoripixeldungeon.items.wands.WandOfBlastWave;
import studio.baka.satoripixeldungeon.mechanics.Ballistica;

/**
 * 红色信号球的伤害机制（用户需求：按消球数造成 25%/50%/75% 攻击伤害；三消时额外造成 75% 伤害，并将目标击飞）。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 点击红球时，在 {@code SignalRedSlashFx.show()}
 * 之后调用 {@link #use(int)}，参数为本点击实际消耗的红球数（散球 1 / 二连组 2 / 三连组 3）。
 *
 * <p>规则：
 * <ul>
 *   <li>目标：与红色斩击特效同一个目标（{@link SignalRedSlashFx#pickTarget(Hero)}：优先
 *       QuickSlotButton.lastTarget，否则视野内最近 ENEMY 敌人）；没有可见敌人 → 不结算伤害（特效仍播）。</li>
 *   <li>基础伤害 = {@code hero.damageRoll()}（当前武器/徒手的一次攻击伤害骰，含力量/狂怒等常规加成）。</li>
 *   <li>伤害百分比：1 消 = 25%，2 消 = 50%，3 消 = 75%（{@code round(base * pct)}，四舍五入）。</li>
 *   <li>三消（3 个红球）：先结算 75%，再<b>额外</b>结算一次 75% 伤害（两次独立 damage 调用，共 150%，
 *       会显示两次伤害数字），然后若目标仍存活则把目标<b>击飞</b>（沿自机→敌人方向击退
 *       {@link #KNOCK_POWER}=2 格，复用 {@link WandOfBlastWave#throwChar} 的击退/撞墙机制）。</li>
 *   <li>伤害来源记为 Hero（保留击杀/经验归属）；不经过敌人 drRoll 闪避（红球攻击必中，闪避只属于普通攻击）。</li>
 * </ul>
 * 改数值：百分比看 {@link #damagePercent(int)}；额外伤害看 {@link #EXTRA_TRIPLE_PCT}；击飞距离改 {@link #KNOCK_POWER}。
 */
public class RedOrbAttack {

    /** 普通三消伤害百分比：25%/50%/75% = 消球数 * 25%。 */
    public static final float PCT_PER_ORB = 0.25f;
    /** 三消时额外造成的伤害百分比（再打一次 75%）。 */
    public static final float EXTRA_TRIPLE_PCT = 0.75f;
    /** 三消击飞距离（格数），复用 WandOfBlastWave.throwChar 的 power（BOSS 减半，IMMOVABLE 无效）。 */
    public static final int KNOCK_POWER = 2;

    public static float damagePercent(int consumed) {
        return Math.max(1, Math.min(3, consumed)) * PCT_PER_ORB;
    }

    /** 点击红球时调用：按消耗红球数结算伤害；三消额外 75% 并击飞目标。 */
    public static void use(int consumed) {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        if (!hero.isAlive()) return;

        Mob target = SignalRedSlashFx.pickTarget(hero);
        if (target == null) return;

        int base = hero.damageRoll();
        if (base < 0) base = 0;

        // 1/2/3 消 -> 25%/50%/75%
        int dmg = Math.round(base * damagePercent(consumed));
        if (dmg > 0) target.damage(dmg, hero);

        if (consumed >= 3) {
            // 三消额外 75% 伤害（独立一次伤害）
            if (target.isAlive()) {
                int extra = Math.round(base * EXTRA_TRIPLE_PCT);
                if (extra > 0) target.damage(extra, hero);
            }
            // 并将目标击飞（沿自机 -> 敌人方向击退）
            if (target.isAlive()) {
                knockAway(hero, target);
            }
        }
    }

    /** 沿自机 -> 敌人方向把目标击退 KNOCK_POWER 格（与 Elastic 附魔相同的 Ballistica 轨迹构造）。 */
    private static void knockAway(Hero hero, Char target) {
        // 自机 -> 目标，并延伸过目标（STOP_TARGET 的 collisionPos 是目标，path 末尾是更远的格子）
        Ballistica trajectory = new Ballistica(hero.pos, target.pos, Ballistica.STOP_TARGET);
        int last = trajectory.path.get(trajectory.path.size() - 1);
        if (last == target.pos) {
            // 极少数情况（例如目标紧贴墙）STOP_TARGET 没延伸出去：直接用 8 方向 sign 方向补一个远离自机的格
            int w = Dungeon.level.width();
            int dx = Integer.signum(target.pos % w - hero.pos % w);
            int dy = Integer.signum(target.pos / w - hero.pos / w);
            int dest = target.pos + dy * w + dx;
            if (dx == 0 && dy == 0) return;
            if (dest < 0 || dest >= Dungeon.level.length()) return;
            trajectory = new Ballistica(hero.pos, dest, Ballistica.PROJECTILE);
        } else {
            trajectory = new Ballistica(trajectory.collisionPos, last, Ballistica.PROJECTILE);
        }
        WandOfBlastWave.throwChar(target, trajectory, KNOCK_POWER);
    }
}
