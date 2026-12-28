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

    /** 阿尔法专精「终式·渊裂」：大招流派——大招「渊裂之术」总伤害 750% → 900%。 */
    ULTIMATE("ultimate"),
    /** 阿尔法专精「共鸣·核心被动」：三消/剑意流派——合并原信号强化与刀光剑意的全部强化。 */
    CORE_PASSIVE("core_passive");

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
        // 2026-12-29 专精改版：旧存档的 SIGNAL_BOOST / SWORD_INTENT 都是核心被动方向，迁移为 CORE_PASSIVE
        if ("SIGNAL_BOOST".equals(value) || "SWORD_INTENT".equals(value)) return CORE_PASSIVE;
        if (value == null || value.isEmpty()) return NONE;
        return valueOf(value);
    }

}
