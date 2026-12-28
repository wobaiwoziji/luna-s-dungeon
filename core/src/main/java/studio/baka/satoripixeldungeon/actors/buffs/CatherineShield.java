package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「凯瑟琳」4 件套的生命护盾（用户 2026-12-28）：受到伤害时获得 10 点护盾（{@code CatherineSet.SHIELD_AMOUNT}）。
 * 继承 {@link ShieldBuff}，由 {@code Char.damage} 的护盾吸收循环自动扣减；护盾值为 0 时自动 detach；
 * 未消耗完前一直存在（{@link #act()} 每回合 spend(TICK) 保持存活），图标 ARMOR 金色，角色身上显示 SHIELDED 状态。
 */
public class CatherineShield extends ShieldBuff {

    {
        type = buffType.POSITIVE;
        announced = false;
    }

    @Override
    public boolean act() {
        if (shielding() <= 0) {
            detach();
            return true;
        }
        spend(TICK);
        return true;
    }

    @Override
    public void fx(boolean on) {
        if (target == null || target.sprite == null) return;
        if (on) target.sprite.add(CharSprite.State.SHIELDED);
        else target.sprite.remove(CharSprite.State.SHIELDED);
    }

    @Override
    public int icon() {
        return BuffIndicator.ARMOR;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.85f, 0.35f, 0.95f);
    }

    @Override
    public String toString() {
        return "凯瑟琳护盾";
    }

    @Override
    public String desc() {
        return "吸收 " + shielding() + " 点伤害。";
    }
}
