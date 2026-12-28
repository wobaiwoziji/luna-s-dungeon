package studio.baka.satoripixeldungeon.actors.buffs;

import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/** 「凯瑟琳」2 件套破防冷却（用户 2026-12-28）：触发后 10 回合内 3 消技能不会再次施加破防。 */
public class CatherineDefenseCooldown extends FlavourBuff {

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
        return "凯瑟琳·破防冷却";
    }

    @Override
    public String desc() {
        return "10 回合内 3 消技能不会再次降低目标防御。";
    }
}
