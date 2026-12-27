package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 剑意·霸体（核心被动“剑意球”相关，用户需求：释放剑气期间获得 **6 回合霸体并免疫攻击**）：
 * 消除剑意球释放剑气时（{@link studio.baka.satoripixeldungeon.actors.hero.SwordIntent#attack(int)} 调
 * {@code Buff.prolong(hero, SwordArmor.class, DURATION)}）获得 6 回合霸体；重复释放会刷新回 6 回合。
 *
 * <p>效果：
 * <ul>
 *   <li><b>免疫攻击（伤害）</b>：{@code Hero.damage(dmg, src)} 在霸体期间直接 return，不扣血也不受伤；</li>
 *   <li>免疫麻痹（Paralysis）与眩晕/混乱（Vertigo）：{@code Hero.add(Buff)} 在霸体期间直接忽略这两种 buff；</li>
 *   <li>免疫击退：{@code WandOfBlastWave.throwChar} 在霸体期间对英雄直接 return。</li>
 * </ul>
 * 图标复用 BuffIndicator.FURY 并染成白红；toString/desc 用中文字面量（不依赖 properties）。
 */
public class SwordArmor extends FlavourBuff {

    /** 霸体持续回合数（用户需求：6 回合）。 */
    public static final float DURATION = 6f;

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
        return "剑意·霸体：免疫攻击、麻痹、眩晕与击退。";
    }
}
