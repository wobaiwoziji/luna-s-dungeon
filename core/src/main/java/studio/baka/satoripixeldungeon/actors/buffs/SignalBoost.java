package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 阿尔法蓝球强化状态（设计文档：docs/superpowers/specs/2026-12-27-blue-orb-boost-design.md）。
 *
 * <p>【规则】
 * <ul>
 *   <li>触发：SignalOrbBar 点击蓝球 → {@link #activate(Hero, int)}，参数为本次点击实际消耗的蓝球数
 *       （成组 3 个 / 未成组时一次清掉全部未成组蓝球 1 或 2 个）。</li>
 *   <li>持续 {@link #DURATION}=5 回合；等级 tier=本次消耗数（1/2/3）。重复触发刷新持续时间并替换等级；
 *       消耗 3 个时同时刷新 {@link Adrenaline}（二倍速）5 回合。</li>
 *   <li>附伤：强化期间阿尔法每次<b>近战命中</b>（Hero.onAttackComplete 命中后调 {@link #onMeleeHit}）
 *       额外结算 2 次 {@code enemy.damage(tier, hero)}，即每次命中 +2/4/6；投掷不触发、未命中不触发、
 *       主伤害击杀后不再结算。</li>
 *   <li>显示：复用 BuffIndicator 图标并染成蓝青色；文案在 messages/actors/actors(_zh).properties；
 *       随 Hero 的 Buff 系统自动存档/读档（TIER 字段）。</li>
 * </ul>
 *
 * <p>【怎么改】时长改 DURATION；等级范围看 tier 字段/set()；附伤次数与数值改 onMeleeHit()；
 * 图标/染色改 icon()/tintIcon()；想给红/黄球加状态可仿照本类新建 Buff 并在 SignalOrbBar.onClick 分支。
 */
public class SignalBoost extends FlavourBuff {

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    public static final float DURATION = 5f;

    private static final String TIER = "tier";

    private int tier = 1;

    public int tier() {
        return tier;
    }

    public void set(int tier) {
        this.tier = Math.max(1, Math.min(3, tier));
    }

    /** Enters or refreshes the enhanced state with the given orb count (1/2/3). */
    public static void activate(Hero hero, int consumed) {
        if (hero == null || consumed <= 0) return;
        SignalBoost boost = Buff.prolong(hero, SignalBoost.class, DURATION);
        boost.set(consumed);
        if (consumed >= 3) {
            Buff.prolong(hero, Adrenaline.class, DURATION);
        }
    }

    /** Called after a landed melee hit; adds two extra hits of {@code tier} damage each. */
    public static void onMeleeHit(Hero hero, Char enemy) {
        if (hero == null || enemy == null) return;
        SignalBoost boost = hero.buff(SignalBoost.class);
        if (boost == null) return;
        for (int i = 0; i < 2 && enemy.isAlive(); i++) {
            enemy.damage(boost.tier, hero);
        }
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(0.35f, 0.75f, 1f, 0.65f);
    }

    @Override
    public String toString() {
        return Messages.get(this, "name");
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc", tier, dispTurns());
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(TIER, tier);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        tier = bundle.getInt(TIER);
    }
}
