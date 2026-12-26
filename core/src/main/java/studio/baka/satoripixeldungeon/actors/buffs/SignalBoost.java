package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * Alpha's blue-orb enhanced state.
 *
 * <p>Consuming blue signal orbs enters this state for {@link #DURATION} turns. The tier equals
 * the number of blue orbs consumed in that single click (1/2/3); while active, every landed
 * melee hit deals two extra damage instances of {@code tier} each. Consuming 3 orbs also grants
 * {@link Adrenaline} (2x speed) for the same duration.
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
