package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「腓特烈」2 件套状态（用户 2026-12-28 第四套）。
 *
 * <p>规则：每次闪避获得 5% 额外伤害加成（{@link #BONUS_PER_STACK}），持续 {@link #DURATION}=5 回合，
 * 最多叠加 {@link #MAX_STACKS}=3 层（+15%）；重复触发刷新持续时间。
 *
 * <p>入口：{@code Char.hit} 判定英雄闪避（defender == Dungeon.hero 且未命中）时调用
 * {@code FrederickSet.onHeroDodged(hero)} → {@link #onDodge(Hero)}（需腓特烈 ≥ 2 件）。
 * 伤害结算：{@code Hero.damageRoll()} 中按 {@code 1 + BONUS_PER_STACK * stacks} 乘算。
 *
 * <p>怎么改：时长改 DURATION；每层加成改 BONUS_PER_STACK；上限改 MAX_STACKS；图标/文案改 icon()/tintIcon()/desc()。
 */
public class FrederickBoost extends FlavourBuff {

    public static final float DURATION = 5f;
    /** 每层额外伤害加成：+5%。 */
    public static final float BONUS_PER_STACK = 0.05f;
    public static final int MAX_STACKS = 3;

    private static final String STACKS = "stacks";

    private int stacks = 0;

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    public int stacks() {
        return stacks;
    }

    private void addStacks(int n) {
        stacks = Math.max(0, Math.min(MAX_STACKS, stacks + Math.max(0, n)));
    }

    /** 闪避触发：仅腓特烈 2 件套及以上生效；刷新 5 回合并 +1 层（上限 3 层）。 */
    public static void onDodge(Hero hero) {
        if (hero == null) return;
        if (Memory.frederickCount(hero) < 2) return;
        FrederickBoost boost = Buff.prolong(hero, FrederickBoost.class, DURATION);
        boost.addStacks(1);
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.62f, 0.82f, 0.9f);
    }

    @Override
    public String toString() {
        return "腓特烈·闪避增伤";
    }

    @Override
    public String desc() {
        return "额外伤害加成 +" + (Math.round(stacks * BONUS_PER_STACK * 100f)) + "%（" + stacks
                + "/" + MAX_STACKS + " 层），剩余 " + dispTurns() + " 回合。";
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(STACKS, stacks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        stacks = bundle.getInt(STACKS);
    }
}
