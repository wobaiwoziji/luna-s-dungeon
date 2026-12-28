package studio.baka.satoripixeldungeon.actors.hero;

import studio.baka.satoripixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

public enum HeroSubClass {

    NONE(null),

    GLADIATOR("gladiator"),
    BERSERKER("berserker"),

    WARLOCK("warlock"),
    BATTLEMAGE("battlemage"),

    ASSASSIN("assassin"),
    SNIPER("sniper"),

    FREERUNNER("freerunner"),
    WARDEN("warden"),

    DEVIL("devil"),
    DESTORYER("destoryer"),

    /** 阿尔法专精「星火·信号强化」：蓝球强化流派（SignalBoost / SignalBoost extra qi 强化）。 */
    SIGNAL_BOOST("signal_boost"),
    /** 阿尔法专精「月华·刀光剑意」：剑意状态流派（SwordState / 剑意剑气 / SwordArmor 强化）。 */
    SWORD_INTENT("sword_intent");

    private final String title;

    HeroSubClass(String title) {
        this.title = title;
    }

    public String title() {
        return Messages.get(this, title);
    }

    public String desc() {
        return Messages.get(this, title + "_desc");
    }

    private static final String SUBCLASS = "subClass";

    public void storeInBundle(Bundle bundle) {
        bundle.put(SUBCLASS, toString());
    }

    public static HeroSubClass restoreInBundle(Bundle bundle) {
        String value = bundle.getString(SUBCLASS);
        return valueOf(value);
    }

}
