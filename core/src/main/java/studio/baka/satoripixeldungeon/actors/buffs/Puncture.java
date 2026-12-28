package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「巴顿」4 件套的刺伤状态（用户 2026-12-28）：攻击使目标陷入刺伤 8 回合。
 * 期间目标伤害抗性降低 7%（Char.damage 中受到的伤害 ×1.07）；
 * 同一目标 10 回合冷却由 {@link PunctureCooldown} 控制；
 * 攻击已刺伤目标触发 200% 伤害爆炸，6 回合冷却由 {@link PunctureBoomCooldown} 控制。
 * 持续回合用 Buff.prolong(target, Puncture.class, 8f) 设置，到期由 FlavourBuff 自动 detach。
 */
public class Puncture extends FlavourBuff {

    {
        type = buffType.NEGATIVE;
        announced = true;
    }

    @Override
    public int icon() {
        return BuffIndicator.BLEEDING;
    }

    @Override
    public String toString() {
        return "刺伤";
    }

    @Override
    public String desc() {
        return "伤害抗性降低 7%，持续 " + dispTurns() + " 回合。";
    }
}
