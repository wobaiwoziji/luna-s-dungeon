package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 剑意·霸体（核心被动“剑意状态”相关）：消除剑意球释放剑气期间（{@link SwordIntent#attack} 时
 * {@code Buff.prolong(hero, SwordArmor.class, 1f)}）获得的短时霸体，持续 1 回合。
 *
 * <p>效果：
 * <ul>
 *   <li>免疫麻痹（Paralysis）与眩晕/混乱（Vertigo）：{@code Hero.add(Buff)} 在霸体期间直接忽略这两种 buff；</li>
 *   <li>免疫击退：{@code WandOfBlastWave.throwChar} 在霸体期间对英雄直接 return。</li>
 * </ul>
 * 图标复用 BuffIndicator.FURY 并染成白红；toString/desc 用中文字面量（不依赖 properties）。
 */
public class SwordArmor extends FlavourBuff {

    {
        type = buffType.POSITIVE;
        announced = false;
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.86f, 0.86f, 0.8f);
    }

    @Override
    public String toString() {
        return "霸体";
    }

    @Override
    public String desc() {
        return "剑意释放期间免疫麻痹、眩晕与击退。";
    }
}
