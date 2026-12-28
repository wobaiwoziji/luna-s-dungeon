package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/** 「巴顿」4 件套爆炸冷却（用户 2026-12-28）：攻击已刺伤目标触发爆炸后，同一目标 6 回合冷却。 */
public class PunctureBoomCooldown extends FlavourBuff {

    {
        type = buffType.NEGATIVE;
        announced = false;
    }

    @Override
    public int icon() {
        return BuffIndicator.NONE;
    }

    @Override
    public String toString() {
        return "刺伤爆炸冷却";
    }

    @Override
    public String desc() {
        return "同一目标 6 回合内不会再次被巴顿的爆炸命中。";
    }
}
