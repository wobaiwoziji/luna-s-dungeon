package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「库莉珂」4 件套的伤害减免状态（用户 2026-12-29 第五套）：释放大招后 5 回合内受到的所有伤害 -20%，
 * 重复释放刷新持续时间。结算在 {@code Hero.damage} 中乘算 {@code 1 - DAMAGE_REDUCTION}。
 */
public class KurikoGuard extends FlavourBuff {

    /** 自身受到的伤害减免 20%。 */
    public static final float DAMAGE_REDUCTION = 0.20f;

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
        icon.tint(1f, 0.8f, 0.45f, 0.92f);
    }

    @Override
    public String toString() {
        return "库莉珂·伤害减免";
    }

    @Override
    public String desc() {
        return "自身受到的伤害 -" + Math.round(DAMAGE_REDUCTION * 100f) + "%，持续 " + dispTurns() + " 回合。";
    }
}
