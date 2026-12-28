package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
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
 *   <li>附伤（用户 2026-12-28 重做）：强化期间阿尔法每次<b>近战命中</b>
 *       （Hero.onAttackComplete 命中后调 {@link #onMeleeHit}）按消球数额外附加 {@link #EXTRA_HITS}=2 次伤害，
 *       每次为攻击伤害 {@code hero.damageRoll()} 的 <b>4%/8%/12%</b>（tier*{@link #PCT_PER_TIER}，
 *       base&gt;0 最低 1；base==0 时 damage(0)）。投掷不触发、未命中不触发、主伤害击杀后不再结算。</li>
 *   <li>强化期间消除剑意球：{@code SwordIntent.attack} 额外释放剑气（每段 8%/16%/24% 攻击伤害，
 *       见 SwordIntent.EXTRA_QI_PCT / EXTRA_QI_COUNT）。</li>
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

    /**
     * 强化状态近战命中的额外伤害（用户需求 2026-12-28 重做）：
     * 攻击时按消球数额外附加 {@link #EXTRA_HITS}=2 次伤害，每次按消球数 1/2/3 为
     * 4%/8%/12% 攻击伤害（{@code round(hero.damageRoll() * tier * PCT_PER_TIER)}，base&gt;0 最低 1；
     * base==0 时 damage(0)）。不再用固定的 tier 点伤害。
     */
    public static final float PCT_PER_TIER = 0.04f;
    public static final int EXTRA_HITS = 2;

    private static final String TIER = "tier";

    private int tier = 1;

    public int tier() {
        return tier;
    }

    public void set(int tier) {
        this.tier = Math.max(1, Math.min(3, tier));
    }

    /** 专精「共鸣·核心被动」（HeroSubClass.CORE_PASSIVE）：强化状态持续 5→8 回合、附伤百分比 ×1.5、额外剑气百分比 ×1.5。 */
    public static boolean isSignalBoostSpec(Hero hero) {
        return hero != null && hero.subClass == HeroSubClass.CORE_PASSIVE;
    }

    /** Enters or refreshes the enhanced state with the given orb count (1/2/3). */
    public static void activate(Hero hero, int consumed) {
        if (hero == null || consumed <= 0) return;
        float dur = isSignalBoostSpec(hero) ? DURATION * 1.6f : DURATION;   // 5 回合 / 专精 8 回合
        SignalBoost boost = Buff.prolong(hero, SignalBoost.class, dur);
        boost.set(consumed);
        if (consumed >= 3) {
            Buff.prolong(hero, Adrenaline.class, dur);
        }
    }

    /**
     * 近战命中后调用（Hero.onAttackComplete）：强化状态期间按消球数 tier（1/2/3）额外附加
     * {@link #EXTRA_HITS}=2 次伤害，每次 = 攻击伤害的 4%/8%/12%（{@code tier * PCT_PER_TIER}），
     * base&gt;0 时最低 1，base==0 时 damage(0)；目标死亡后剩余次数不再结算。
     */
    public static void onMeleeHit(Hero hero, Char enemy) {
        if (hero == null || enemy == null) return;
        SignalBoost boost = hero.buff(SignalBoost.class);
        if (boost == null) return;
        int base = hero.damageRoll();
        if (base < 0) base = 0;
        float mult = isSignalBoostSpec(hero) ? 1.5f : 1f;   // 核心被动专精附伤 4/8/12% → 6/12/18%
        int dmg = base <= 0 ? 0 : Math.max(1, Math.round(base * boost.tier * PCT_PER_TIER * mult));
        for (int i = 0; i < EXTRA_HITS; i++) {
            if (!enemy.isAlive()) break;
            enemy.damage(dmg, hero);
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
        return Messages.get(this, "desc", dispTurns());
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
