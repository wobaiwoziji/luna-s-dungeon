package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 核心被动“剑意状态”的计时 Buff（用户需求：剑意状态持续 6 个回合）。
 *
 * <p>进入剑意状态时 {@code SignalOrbs.enterSwordState()} 调
 * {@code Buff.prolong(hero, SwordState.class, DURATION)}（6 回合）。每回合由 FlavourBuff.act()
 * 到期自动 {@link #detach()}，在 detach 中调 {@link SignalOrbs#exitSwordState()}：
 * 剑意状态结束，剩余剑意球变回红/蓝/黄随机普通球（避免永久享受 200% 剑气），blueTripleReady 清零，
 * 需要重新“蓝球三消 + 任意三消”才能再次进入。
 *
 * <p>剩余回合数由 Buff 自身时间保存（随存档恢复）；UI 图标复用 FURY 染银白。
 */
public class SwordState extends FlavourBuff {

    /** 剑意状态持续回合数（用户需求 6 回合）。 */
    public static final float DURATION = 6f;

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    @Override
    public void detach() {
        // 到期/被移除：结束剑意状态（剩余剑意球还原为普通球、blueTripleReady 清零）
        SignalOrbs.exitSwordState();
        super.detach();
    }

    @Override
    public int icon() {
        return BuffIndicator.FURY;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(0.86f, 0.93f, 1f, 0.9f);
    }

    @Override
    public String toString() {
        return "剑意";
    }

    @Override
    public String desc() {
        return "信号球已转化为剑意球，点击释放 200% 剑气；剩余 " + dispTurns() + " 回合。";
    }
}
