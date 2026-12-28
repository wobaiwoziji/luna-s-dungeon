package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/** 「凯瑟琳」4 件套冷却（用户 2026-12-28）：受到伤害触发护盾/增伤后，8 回合内不会再次触发。 */
public class CatherineRageCooldown extends FlavourBuff {

    {
        type = buffType.NEUTRAL;
        announced = false;
    }

    @Override
    public int icon() {
        return BuffIndicator.NONE;
    }

    @Override
    public String toString() {
        return "凯瑟琳·4件套冷却";
    }

    @Override
    public String desc() {
        return "8 回合内受到伤害不会再次触发护盾与增伤。";
    }
}
