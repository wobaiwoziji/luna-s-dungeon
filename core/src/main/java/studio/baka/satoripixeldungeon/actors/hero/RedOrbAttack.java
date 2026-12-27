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
 *   <li>三消（3 个红球）：<b>先击飞</b>目标（沿自机→敌人方向击退 {@link #KNOCK_POWER}=2 格，复用
 *       {@link WandOfBlastWave#throwChar} 的击退/撞墙机制；目标此刻一定还活着，之后伤害即使致死也会被
 *       打飞出去），再结算 75% 伤害并<b>额外</b>结算一次 75% 伤害（两次独立 damage 调用，共 150%，
 *       会显示两次伤害数字）。击飞轨迹用 Repulsion 符文同款构造：目标格向远离自机的 8 方向取下一格做
 *       Ballistica 目标（MAGIC_BOLT），目标身后是墙/无空位时抛掷距离为 0 自动不移动。</li>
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

        // 三消：先击飞（此刻目标必然还活着；之后伤害即使把它打死也照常结算、动画也会把它打飞出去）。
        // 之前是先结算完两段伤害再击飞，导致目标常被 75%+75% 打死而看不到击飞、或轨迹构造出错。
        if (consumed >= 3 && target.isAlive()) {
            knockAway(hero, target);
        }

        // 1/2/3 消 -> 25%/50%/75%
        int dmg = Math.round(base * damagePercent(consumed));
        if (dmg > 0) target.damage(dmg, hero);

        if (consumed >= 3) {
            // 三消额外 75% 伤害（独立一次伤害）
            if (target.isAlive()) {
                int extra = Math.round(base * EXTRA_TRIPLE_PCT);
                if (extra > 0) target.damage(extra, hero);
            }
        }
    }

    /**
     * 沿自机 -> 敌人方向把目标击退 KNOCK_POWER 格。
     * 用 Repulsion 符文同款构造：目标格向远离自机的 8 方向取下一格作为 Ballistica 目标
     * （路径从 target.pos 开始，MAGIC_BOLT 在墙/其他角色处停下），再由 WandOfBlastWave.throwChar 执行击退
     * （墙后没空位时 dist=0 自动不移动；BOSS 距离减半、IMMOVABLE 无效）。
     */
    private static void knockAway(Hero hero, Char target) {
        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int tx = target.pos % w, ty = target.pos / w;
        int sx = Integer.signum(tx - (hero.pos % w));
        int sy = Integer.signum(ty - (hero.pos / w));
        if (sx == 0 && sy == 0) return;
        int ox = tx + sx, oy = ty + sy;
        if (ox < 0 || ox >= w || oy < 0 || oy >= h) return;   // 目标已在边界、身后出界 -> 无法击飞
        int opposite = oy * w + ox;
        Ballistica trajectory = new Ballistica(target.pos, opposite, Ballistica.MAGIC_BOLT);
        WandOfBlastWave.throwChar(target, trajectory, KNOCK_POWER);
    }
}
