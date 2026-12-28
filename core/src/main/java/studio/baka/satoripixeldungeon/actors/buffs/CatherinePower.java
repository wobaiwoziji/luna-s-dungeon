package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「凯瑟琳」4 件套的增伤状态（用户 2026-12-28）：受到伤害时触发，自身伤害提高 15%，持续 5 回合。
 * 伤害结算在 {@code Hero.damageRoll()} 中乘算 {@code 1 + DMG_BONUS}；冷却由 {@link CatherineRageCooldown} 控制（8 回合）。
 */
public class CatherinePower extends FlavourBuff {

    /** 自身伤害提升 15%。 */
    public static final float DMG_BONUS = 0.15f;

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.85f, 0.3f, 0.9f);
    }

    @Override
    public String toString() {
        return "凯瑟琳·伤害提升";
    }

    @Override
    public String desc() {
        return "自身伤害 +" + Math.round(DMG_BONUS * 100f) + "%，持续 " + dispTurns() + " 回合。";
    }
}
