package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/** 「巴顿」4 件套刺伤施加冷却（用户 2026-12-28）：同一目标 10 回合内不会再次被施加刺伤。 */
public class PunctureCooldown extends FlavourBuff {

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
        return "刺伤冷却";
    }

    @Override
    public String desc() {
        return "同一目标 10 回合内不会再次陷入巴顿的刺伤。";
    }
}
