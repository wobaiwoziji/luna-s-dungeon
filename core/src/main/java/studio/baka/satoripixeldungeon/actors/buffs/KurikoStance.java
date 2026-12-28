package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「库莉珂」4 件套的霸体状态（用户 2026-12-29 第五套）：释放大招后 5 回合内免疫麻痹（Paralysis）、
 * 眩晕/混乱（Vertigo）与击退（WandOfBlastWave），重复释放刷新持续时间。
 *
 * <p>与剑意·{@link SwordArmor} 的区别：本状态只免疫控制/击退，<b>不免疫伤害</b>；
 * 受到伤害仍按 {@link KurikoGuard} 减免 20%（霸体+减伤共同构成 4 件套的生存效果）。
 * 检查点：{@code Hero.add}、{@code WandOfBlastWave.throwChar}。
 */
public class KurikoStance extends FlavourBuff {

    {
        type = buffType.POSITIVE;
        announced = false;
    }

    @Override
    public int icon() {
        return BuffIndicator.IMMUNITY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.85f, 0.45f, 0.9f);
    }

    @Override
    public String toString() {
        return "库莉珂·霸体";
    }

    @Override
    public String desc() {
        return "霸体：免疫麻痹、眩晕与击退（不免疫伤害），剩余 " + dispTurns() + " 回合。";
    }
}
