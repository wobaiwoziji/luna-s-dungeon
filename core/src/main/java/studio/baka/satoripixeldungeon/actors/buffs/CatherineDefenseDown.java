package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「凯瑟琳」2 件套的破防状态（用户 2026-12-28）：3 消技能使目标防御降低 20%，持续 8 回合。
 * 期间目标受到的伤害 ×{@link #MULT}（+20%），在 {@code Char.damage} 中结算；
 * 施加间隔（全局 10 回合冷却）由英雄身上的 {@link CatherineDefenseCooldown} 控制。
 * 持续回合用 {@code Buff.prolong(target, CatherineDefenseDown.class, 8f)} 设置，FlavourBuff 到期自动 detach。
 */
public class CatherineDefenseDown extends FlavourBuff {

    /** 防御降低 20% 等价于受到的伤害 +20%（×1.2），与巴顿刺伤（×1.07）同一套实现方式。 */
    public static final float MULT = 1.2f;

    {
        type = buffType.NEGATIVE;
        announced = true;
    }

    @Override
    public int icon() {
        return BuffIndicator.WEAKNESS;
    }

    @Override
    public String toString() {
        return "破防";
    }

    @Override
    public String desc() {
        return "防御降低 20%（受到的伤害 +20%），持续 " + dispTurns() + " 回合。";
    }
}
