package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/** 「腓特烈」4 件套冷却（用户 2026-12-28 第四套）：闪避触发全场减速与 15% 减伤后，8 回合内不会再次触发。 */
public class FrederickGuardCooldown extends FlavourBuff {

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
        return "腓特烈·4件套冷却";
    }

    @Override
    public String desc() {
        return "8 回合内闪避不会再次触发全场减速与减伤。";
    }
}
