package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「腓特烈」4 件套的防护状态（用户 2026-12-28 第四套）：闪避触发后，持续 4 回合内
 * 来自敌人的伤害减免 15%（{@link #DAMAGE_REDUCTION}，{@code Hero.damage} 中乘算）。
 * 触发时同时使全场敌人速度减半（复用 {@link Slow}，4 回合）；冷却由 {@link FrederickGuardCooldown} 控制（8 回合）。
 */
public class FrederickGuard extends FlavourBuff {

    /** 来自敌人的伤害减免 15%。 */
    public static final float DAMAGE_REDUCTION = 0.15f;

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    @Override
    public int icon() {
        return BuffIndicator.ARMOR;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(0.85f, 0.7f, 1f, 0.9f);
    }

    @Override
    public String toString() {
        return "腓特烈·减伤";
    }

    @Override
    public String desc() {
        return "来自敌人的伤害 -" + Math.round(DAMAGE_REDUCTION * 100f) + "%，持续 " + dispTurns() + " 回合。";
    }
}
