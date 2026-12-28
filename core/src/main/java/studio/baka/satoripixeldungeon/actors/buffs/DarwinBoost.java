package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「达尔文」2 件套状态（用户 2026-12-28）。
 *
 * <p>规则：每消除 1 个信号球，额外伤害加成 +3%（{@link #BONUS_PER_STACK}），
 * 持续 {@link #DURATION}=4 回合，最多叠加 {@link #MAX_STACKS}=5 层（+15%）；
 * 重复触发刷新持续时间（每次消球都把剩余回合重置为 4）。
 *
 * <p>入口：{@code SignalOrbBar.OrbButton.onClick()} → {@code DarwinSet.onOrbConsumed(hero, consumed, color)}
 * → {@link #onOrbsConsumed(Hero, int)}（需达尔文 >= 2 件）。一次消 consumed 个球就叠 consumed 层（上限 5）。
 * 伤害结算：{@code Hero.damageRoll()} 中按 {@code 1 + BONUS_PER_STACK * stacks} 乘算；
 * 所有以 hero.damageRoll() 为基数的攻击/消球伤害都享受加成。
 *
 * <p>怎么改：时长改 DURATION；每层加成改 BONUS_PER_STACK；上限改 MAX_STACKS；图标/文案改 icon()/tintIcon()/desc()。
 */
public class DarwinBoost extends FlavourBuff {

    public static final float DURATION = 4f;
    /** 每层额外伤害加成：+3%。 */
    public static final float BONUS_PER_STACK = 0.03f;
    public static final int MAX_STACKS = 5;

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

    /** 消除信号球时调用：仅达尔文 2 件套及以上生效；刷新 4 回合并叠加 consumed 层（上限 5）。 */
    public static void onOrbsConsumed(Hero hero, int consumed) {
        if (hero == null || consumed <= 0) return;
        if (Memory.darwinCount(hero) < 2) return;
        DarwinBoost boost = Buff.prolong(hero, DarwinBoost.class, DURATION);
        boost.addStacks(consumed);
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.82f, 0.3f, 0.85f);
    }

    @Override
    public String toString() {
        return "达尔文·伤害加成";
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
