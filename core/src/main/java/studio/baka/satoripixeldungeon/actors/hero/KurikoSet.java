package studio.baka.satoripixeldungeon.actors.hero;

import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.KurikoGuard;
import studio.baka.satoripixeldungeon.actors.buffs.KurikoPower;
import studio.baka.satoripixeldungeon.actors.buffs.KurikoStance;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.utils.GLog;

/**
 * 「库莉珂」套装的战斗逻辑（用户 2026-12-29 第五套，与巴顿/达尔文/凯瑟琳/腓特烈并存）。
 *
 * <p>【规则】
 * <ul>
 *   <li>2 件套：消球时额外获得 {@link #ENERGY_GAIN_BONUS}=20% 能量（每消 1 球 1.2 能量，见
 *       {@code Hero.addOrbEnergy}）；必杀技（大招）所需能量减少 {@link #ULT_COST_REDUCTION}=20%
 *       （45 → 36，见 {@code Hero.ultEnergyCost()}）。</li>
 *   <li>4 件套：释放必杀技（大招）时，使自身额外伤害加成提升 {@link #ULT_DMG_BONUS}=15%
 *       （{@link KurikoPower}，持续 {@link #ULT_DMG_TURNS}=10 回合，重复触发刷新），
 *       并获得霸体（{@link KurikoStance}：免疫麻痹/眩晕/击退）与伤害减免
 *       {@link #ULT_DAMAGE_REDUCTION}=20%（{@link KurikoGuard}），持续 {@link #ULT_GUARD_TURNS}=5 回合，
 *       重复触发刷新。</li>
 * </ul>
 *
 * <p>入口：{@code ui/AlphaUltimateButton.onClick} 成功释放大招后调用 {@link #onUltReleased(Hero)}；
 * 2 件套能量部分在 {@code Hero.addOrbEnergy / ultEnergyCost} 与 {@code SignalOrbBar.onClick} 中结算。
 */
public class KurikoSet {

    /** 2 件套：消球额外能量 +20%。 */
    public static final float ENERGY_GAIN_BONUS = 0.20f;
    /** 2 件套：必杀技（大招）所需能量 -20%。 */
    public static final float ULT_COST_REDUCTION = 0.20f;

    /** 4 件套：自身额外伤害加成 +15%。 */
    public static final float ULT_DMG_BONUS = 0.15f;
    /** 4 件套：伤害加成持续 10 回合。 */
    public static final float ULT_DMG_TURNS = 10f;
    /** 4 件套：霸体/伤害减免持续 5 回合。 */
    public static final float ULT_GUARD_TURNS = 5f;
    /** 4 件套：受到伤害减免 20%。 */
    public static final float ULT_DAMAGE_REDUCTION = 0.20f;

    /** 释放大招时调用（由大招按钮在成功开始演出后调用）；库莉珂 ≥4 件才生效。 */
    public static void onUltReleased(Hero hero) {
        if (hero == null || !hero.isAlive()) return;
        if (Memory.kurikoCount(hero) < 4) return;
        Buff.prolong(hero, KurikoPower.class, ULT_DMG_TURNS);
        Buff.prolong(hero, KurikoStance.class, ULT_GUARD_TURNS);
        Buff.prolong(hero, KurikoGuard.class, ULT_GUARD_TURNS);
        GLog.p("库莉珂 4 件套：额外伤害 +" + Math.round(ULT_DMG_BONUS * 100f) + "%（" + (int) ULT_DMG_TURNS
                + " 回合），霸体 + 减伤 " + Math.round(ULT_DAMAGE_REDUCTION * 100f) + "%（"
                + (int) ULT_GUARD_TURNS + " 回合）");
    }
}
