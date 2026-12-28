package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「库莉珂」4 件套的伤害提升状态（用户 2026-12-29 第五套）：释放大招时触发，自身额外伤害加成 +15%，
 * 持续 10 回合，重复释放刷新持续时间。伤害结算在 {@code Hero.damageRoll()} 中乘算 {@code 1 + DMG_BONUS}；
 * 同时获得的霸体/减伤见 {@link KurikoStance} / {@link KurikoGuard}。
 */
public class KurikoPower extends FlavourBuff {

    /** 自身额外伤害加成 +15%。 */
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
        icon.tint(1f, 0.9f, 0.55f, 0.92f);
    }

    @Override
    public String toString() {
        return "库莉珂·伤害提升";
    }

    @Override
    public String desc() {
        return "自身额外伤害加成 +" + Math.round(DMG_BONUS * 100f) + "%，持续 " + dispTurns() + " 回合。";
    }
}
