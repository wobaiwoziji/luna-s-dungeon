package studio.baka.satoripixeldungeon.items;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.sprites.ItemSpriteSheet;

/**
 * 「意识」卡片（用户 2026-12-28 参考图与设定）：战双帕弥什的意识套装卡。
 *
 * <p>第一套意识「巴顿」（{@link #SET_PATTON}）：共 6 张，号位 1..6，固定对应意识卡槽
 * （2 排 × 3 列）中的 6 个格子；从左往右每列上下号位为 3/6、2/5、1/4，即
 * 上排 3 2 1、下排 6 5 4（见 {@code WndMemorySlots.slotForGrid}）。
 *
 * <p>获取途径：
 * <ul>
 *   <li>每两层（偶数层，非 Boss 层）全图随机掉落 1 张（Level.create → itemsToSpawn）；</li>
 *   <li>开宝箱 20% 概率与其他物品同时掉落（Heap.open）；</li>
 *   <li>打怪 8% 小概率掉落、Boss 必定掉落 1 张（Mob.rollToDropLoot）；</li>
 *   <li>商店 NPC 对话选择「购买意识」，六张不同号位各 110 金币（WndBuyMemories）。</li>
 * </ul>
 *
 * <p>镶嵌在防具的「意识卡槽」（{@code BrokenSeal.memories[slot-1]}）中：
 * <ul>
 *   <li>每颗意识使英雄防御 +1（Hero.drRoll 读取 {@code memoryCount()}）；</li>
 *   <li>2 件套「巴顿」：攻击 +3%（Hero.damageRoll）、伤害 +7%（Hero.attackProc）；</li>
 *   <li>4 件套「巴顿」：额外伤害加成 +10%（合计伤害 +17%）；攻击使目标刺伤 8 回合
 *       （伤害抗性 -7%，对同一目标 10 回合冷却）；攻击已刺伤目标触发爆炸 200% 伤害
 *       （对同一目标 6 回合冷却）。见 {@code Puncture} / {@code Hero.attackProc} / {@code Char.damage}。</li>
 * </ul>
 */
public class Memory extends Item {

    public static final String SET_PATTON = "patton";
    public static final int SLOTS = 6;
    public static final int PRICE = 110;

    /** 意识套装 key（后续新套装在此扩展）。 */
    public String set = SET_PATTON;
    /** 号位 1..6，对应意识卡槽的 6 个格子。 */
    public int slot = 1;

    private static final String SET = "set";
    private static final String SLOT = "slot";

    {
        image = ItemSpriteSheet.PATTON_MEMORY_1;
        stackable = false;
        unique = false;
        bones = false;
        cursedKnown = levelKnown = true;
    }

    public Memory() {
        updateImage();
    }

    public Memory(String set, int slot) {
        this.set = set;
        this.slot = Math.max(1, Math.min(SLOTS, slot));
        this.name = name();
        updateImage();
    }

    /** 用户 2026-12-28：按号位换用对应的卡片像素画（items.png 最后一行 PATTON_MEMORY_1..6）。 */
    private void updateImage() {
        image = ItemSpriteSheet.PATTON_MEMORY_1 + (Math.max(1, Math.min(SLOTS, slot)) - 1);
    }

    /** 随机一张「巴顿」意识（号位随机 1..6）。 */
    public static Memory randomCard() {
        return new Memory(SET_PATTON, Random.Int(1, SLOTS + 1));
    }

    /** 指定号位的「巴顿」意识。 */
    public static Memory patton(int slot) {
        return new Memory(SET_PATTON, slot);
    }

    public boolean isSet(String setKey) {
        return set != null && set.equals(setKey);
    }

    /** 英雄防具的意识卡槽里已镶嵌的「巴顿」件数（0..6）。 */
    public static int pattonCount(Hero hero) {
        if (hero == null || hero.belongings == null || hero.belongings.armor == null) return 0;
        BrokenSeal seal = hero.belongings.armor.checkSeal();
        return seal == null ? 0 : seal.countSet(SET_PATTON);
    }

    @Override
    public String name() {
        return Messages.get(this, "name", slot);
    }

    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public boolean isIdentified() {
        return true;
    }

    @Override
    public int price() {
        return PRICE;
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc");
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(SET, set);
        bundle.put(SLOT, slot);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        if (bundle.contains(SET)) set = bundle.getString(SET);
        slot = bundle.contains(SLOT) ? bundle.getInt(SLOT) : 1;
        name = name();
        updateImage();
    }
}
