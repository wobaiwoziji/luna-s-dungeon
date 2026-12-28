package studio.baka.satoripixeldungeon.items.weapon;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.items.Item;
import studio.baka.satoripixeldungeon.items.weapon.melee.MeleeWeapon;
import studio.baka.satoripixeldungeon.items.weapon.missiles.MissileWeapon;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.scenes.CellSelector;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.HeroSprite;
import studio.baka.satoripixeldungeon.sprites.ItemSpriteSheet;
import studio.baka.satoripixeldungeon.utils.GLog;
import studio.baka.satoripixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.effects.Speck;

import java.util.ArrayList;

/**
 * 阿尔法初始武器「红樱」（原 WornShortsword 恋恋的刀 改；用户 2026-12-28 新机制）：
 *
 * <p>【规则】
 * <ul>
 *   <li>只有<b>阿尔法（WARRIOR）装备红樱</b>时信号球三消机制才启用；换成别的武器时不获得新球、
 *       已有信号球在 UI 上变灰且无法点击（见 SignalOrbBar / SignalOrbs / SignalReadyFx 的
 *       {@link #isEquipped(Hero)} 检查）。</li>
 *   <li><b>不支持强化卷轴</b>：{@link #isUpgradable()} = false（ScrollOfUpgrade 选不到它）。</li>
 *   <li><b>强化按钮（只能喂近战武器）</b>：{@link #execute} 的 AC_ENHANCE 用 WndBag.Mode.WEAPON 选一把
 *       MeleeWeapon 吃掉；累计喂 3 把 → 红樱伤害 +1（{@link #fedMelee}/3，平铺加到 min/max）。</li>
 *   <li><b>升阶按钮（只能喂另一把红樱）</b>：AC_ASCEND 选择背包里另一把 WornShortsword 吃掉；最多 2 阶，
 *       每阶 +3 伤害。<br>
 *       1 阶解锁效果①：消除信号球时（任意颜色）每颗累积 1 层剑意（{@link #orbStacks}，上限 10 层），
 *       每层使红樱伤害 +2%（{@code damageRoll} 中 ×(1+0.02*stacks)）；<br>
 *       2 阶解锁效果②：进入剑气状态（核心）时额外获得 1 个剑意球（见 SignalOrbs.enterSwordState）。</li>
 *   <li>商店固定刷新：仅当玩家角色为阿尔法时每个商店额外上架一把红樱，售价 648 金币（{@link #price()}，
 *       见 ShopRoom.generateItems）。</li>
 *   <li>存档：fedMelee / ascension / orbStacks 存 Bundle（hy_fed / hy_asc / hy_stacks）。</li>
 * </ul>
 */
public class WornShortsword extends Weapon {

    public static final String AC_TP = "TP";
    public static final String AC_ASCEND = "ASCEND";
    public static final String AC_ENHANCE = "ENHANCE";

    /** 喂过的近战武器总数（每 3 把 +1 伤害）。 */
    public int fedMelee = 0;
    /** 升阶等级 0..2（每阶 +3 伤害，1 阶解锁剑意层数，2 阶解锁剑意球 +1）。 */
    public int ascension = 0;
    /** 剑意层数 0..10（1 阶后消除信号球累积，每消 1 颗 +1 层，每层红樱伤害 +2%）。 */
    public int orbStacks = 0;

    public static final int ASCEND_MAX = 2;
    public static final int MAX_ORB_STACKS = 10;
    public static final float STACK_PCT = 0.02f;
    public static final int PRICE = 648;

    public boolean sniperSpecial = false;
    public int tier;
    public static final int manaRequire = 6;

    private static final String HY_FED = "hy_fed";
    private static final String HY_ASC = "hy_asc";
    private static final String HY_STACKS = "hy_stacks";

    {
        defaultAction = AC_EQUIP;

        usesTargeting = false;

        // 允许重复存在（商店/初始可各有一把，用于升阶互喂）
        unique = false;

        image = ItemSpriteSheet.WORN_SHORTSWORD;

        tier = 0;

        bones = false;
    }

    /** 是否是红樱（WornShortsword 实例）。 */
    public static boolean isHongYing(Item item) {
        return item instanceof WornShortsword;
    }

    /** 只有阿尔法（WARRIOR）正装备着红樱时返回 true —— 三消机制启用条件。 */
    public static boolean isHeld(Hero hero) {
        return hero != null
                && hero.isAlive()
                && hero.heroClass == HeroClass.WARRIOR
                && hero.belongings != null
                && hero.belongings.weapon instanceof WornShortsword;
    }

    /** 当前装备的红樱（否则 null）。 */
    public static WornShortsword equipped(Hero hero) {
        return isHeld(hero) ? (WornShortsword) hero.belongings.weapon : null;
    }

    /** 累计喂食 + 升阶带来的平铺伤害加成：每 3 把近战武器 +1，每阶 +3。 */
    public int flatBonus() {
        return fedMelee / 3 + ascension * 3;
    }

    /** 效果①：消除信号球时累积剑意层数（1 阶解锁，上限 10 层，每消 1 颗 +1 层）。 */
    public void addOrbStacks(int consumedOrbs) {
        if (ascension < 1 || consumedOrbs <= 0) return;
        orbStacks = Math.min(MAX_ORB_STACKS, orbStacks + consumedOrbs);
        updateQuickslot();
    }

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        // 红樱界面的两个额外按钮：升阶（只能喂红樱） / 强化（只能喂近战武器）
        actions.add(AC_ASCEND);
        actions.add(AC_ENHANCE);
        return actions;
    }

    @Override
    public void execute(Hero hero, String action) {

        super.execute(hero, action);

        if (action.equals(AC_ASCEND)) {
            if (ascension >= ASCEND_MAX) {
                GLog.w(Messages.get(this, "ascend_max"));
                return;
            }
            curUser = hero;
            curItem = this;
            GameScene.selectItem(ascendSelector, WndBag.Mode.ALL, Messages.get(this, "prompt_ascend"));
        } else if (action.equals(AC_ENHANCE)) {
            curUser = hero;
            curItem = this;
            GameScene.selectItem(enhanceSelector, WndBag.Mode.WEAPON, Messages.get(this, "prompt_enhance"));
        }
    }

    /** 升阶选材：只能选另一把红樱（WornShortsword）。 */
    private final WndBag.Listener ascendSelector = item -> {
        if (item == null) return;
        if (!(item instanceof WornShortsword) || item == WornShortsword.this) {
            GLog.w(Messages.get(this, "ascend_need_hongying"));
            return;
        }
        item.detach(curUser.belongings.backpack);
        ascension = Math.min(ASCEND_MAX, ascension + 1);
        curUser.sprite.centerEmitter().start(Speck.factory(Speck.UP), 0.05f, 10);
        Sample.INSTANCE.play(Assets.SND_EVOKE);
        GLog.p(Messages.get(this, "ascended", ascension));
        if (ascension == 1) GLog.p(Messages.get(this, "ascend_unlock_1"));
        if (ascension == 2) GLog.p(Messages.get(this, "ascend_unlock_2"));
        updateQuickslot();
    };

    /** 强化选材：只能选近战武器（MeleeWeapon），每喂 3 把 +1 伤害。 */
    private final WndBag.Listener enhanceSelector = item -> {
        if (item == null) return;
        if (!(item instanceof MeleeWeapon)) {
            GLog.w(Messages.get(this, "enhance_need_melee"));
            return;
        }
        item.detach(curUser.belongings.backpack);
        fedMelee++;
        curUser.sprite.centerEmitter().start(Speck.factory(Speck.KIT), 0.05f, 8);
        Sample.INSTANCE.play(Assets.SND_EVOKE);
        if (fedMelee % 3 == 0) {
            GLog.p(Messages.get(this, "fed_bonus"));
        } else {
            GLog.p(Messages.get(this, "fed", fedMelee % 3));
        }
        updateQuickslot();
    };

    /** 红樱不支持强化卷轴（ScrollOfUpgrade 只列 isUpgradable 的物品）。 */
    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public boolean isIdentified() {
        return true;
    }

    @Override
    public String info() {

        String info = desc();

        if (levelKnown) {
            info += "\n\n" + Messages.get(MeleeWeapon.class, "stats_known", tier, augment.damageFactor(min()), augment.damageFactor(max()), STRReq());
            if (STRReq() > Dungeon.hero.STR()) {
                info += " " + Messages.get(Weapon.class, "too_heavy");
            } else if (Dungeon.hero.STR() > STRReq()) {
                info += " " + Messages.get(Weapon.class, "excess_str", Dungeon.hero.STR() - STRReq());
            }
        } else {
            info += "\n\n" + Messages.get(MeleeWeapon.class, "stats_unknown", tier, min(0), max(0), STRReq(0));
            if (STRReq(0) > Dungeon.hero.STR()) {
                info += " " + Messages.get(Weapon.class, "probably_too_heavy");
            }
        }

        String statsInfo = statsInfo();
        if (!statsInfo.equals("")) info += "\n\n" + statsInfo;

        switch (augment) {
            case SPEED:
                info += "\n\n" + Messages.get(Weapon.class, "faster");
                break;
            case DAMAGE:
                info += "\n\n" + Messages.get(Weapon.class, "stronger");
                break;
            case NONE:
        }

        if (enchantment != null && (cursedKnown || !enchantment.curse())) {
            info += "\n\n" + Messages.get(Weapon.class, "enchanted", enchantment.name());
            info += " " + Messages.get(enchantment, "desc");
        }

        if (cursed && isEquipped(Dungeon.hero)) {
            info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
        } else if (cursedKnown && cursed) {
            info += "\n\n" + Messages.get(Weapon.class, "cursed");
        } else if (!isIdentified() && cursedKnown) {
            info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
        }

        return info;
    }

    public String statsInfo() {
        return Messages.get(this, "stats_desc", ascension, fedMelee % 3, flatBonus(), orbStacks);
    }

    @Override
    public int price() {
        // 商店固定售价 648 金币（用户需求）
        return PRICE;
    }

    @Override
    public int min(int lvl) {
        return (int) Math.pow(lvl, 2) + flatBonus();
    }

    @Override
    public int max(int lvl) {
        return (int) Math.pow(lvl, 2) + 1 + flatBonus();
    }

    public int STRReq(int lvl) {
        lvl = Math.max(0, lvl);
        //strength req decreases at +1,+3,+6,+10,etc.
        return (8 + tier * 2) - (int) (Math.sqrt(8 * lvl + 1) - 1) / 2;
    }

    @Override
    public int damageRoll(Char owner) {
        int damage = augment.damageFactor(super.damageRoll(owner));

        if (owner instanceof Hero) {
            int exStr = ((Hero) owner).STR() - STRReq();
            if (exStr > 0) {
                damage += Random.IntRange(0, exStr);
            }
        }
        // 升阶 1 阶效果：每层剑意使红樱伤害 +2%（上限 10 层 = +20%）
        if (ascension >= 1 && orbStacks > 0 && damage > 0) {
            damage = Math.max(1, Math.round(damage * (1f + STACK_PCT * orbStacks)));
        }
        return damage;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(HY_FED, fedMelee);
        bundle.put(HY_ASC, ascension);
        bundle.put(HY_STACKS, orbStacks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        fedMelee = bundle.contains(HY_FED) ? bundle.getInt(HY_FED) : 0;
        ascension = bundle.contains(HY_ASC) ? bundle.getInt(HY_ASC) : 0;
        orbStacks = bundle.contains(HY_STACKS) ? bundle.getInt(HY_STACKS) : 0;
    }

    private final CellSelector.Listener shooter = new CellSelector.Listener() {
        @Override
        public void onSelect(Integer target) {
            if (target != null) {
                knockArrow().cast(curUser, target);
            }
        }

        @Override
        public String prompt() {
            return Messages.get(SpiritBow.class, "prompt");
        }
    };

    public WornShortsword.SpiritArrow knockArrow() {
        return new WornShortsword.SpiritArrow();
    }

    public class SpiritArrow extends MissileWeapon {

        {
            image = ItemSpriteSheet.SPIRIT_ARROW;
        }

        @Override
        public int damageRoll(Char owner) {
            return WornShortsword.this.damageRoll(owner);
        }

        @Override
        public boolean hasEnchant(Class<? extends Enchantment> type, Char owner) {
            return WornShortsword.this.hasEnchant(type, owner);
        }

        @Override
        public int proc(Char attacker, Char defender, int damage) {
            return WornShortsword.this.proc(attacker, defender, damage);
        }

        @Override
        public float speedFactor(Char user) {
            return WornShortsword.this.speedFactor(user);
        }

        @Override
        public float accuracyFactor(Char owner) {
            if (sniperSpecial && WornShortsword.this.augment == Augment.DAMAGE) {
                return Float.POSITIVE_INFINITY;
            } else {
                return super.accuracyFactor(owner);
            }
        }
    }
}
