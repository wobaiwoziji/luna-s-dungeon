package studio.baka.satoripixeldungeon.items;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.sprites.ItemSpriteSheet;

/**
 * 「意识」卡片（用户 2026-12-28 参考图与设定）：战双帕弥什的意识套装卡。
 *
 * <p>每套意识共 6 张，号位 1..6，固定对应意识卡槽（2 排 × 3 列）中的 6 个格子；
 * 用户 2026-12-28 确认卡槽顺序为上排 1 2 3、下排 4 5 6（见 {@code WndMemorySlots.slotForGrid}）。
 *
 * <p>已有的套装（{@link #set} 字段；新套装在 {@link #randomCard()} / {@link #artAsset()} /
 * {@link #updateImage()} 与属性文件里扩展）：
 * <ul>
 *   <li><b>巴顿</b>（{@link #SET_PATTON}）：2 件套攻击 +3%、伤害 +7%；4 件套额外伤害 +10%、
 *       攻击施加刺伤 8 回合（抗性 -7%，同目标 10 回合冷却）、攻击刺伤目标爆炸 200%
 *       （同目标 6 回合冷却）。</li>
 *   <li><b>凯瑟琳</b>（{@link #SET_CATHERINE}）：2 件套 3 消技能使目标防御降低 20%（受到的伤害 +20%），
 *       持续 8 回合、10 回合冷却（{@code CatherineDefenseDown} / {@code CatherineDefenseCooldown}）；
 *       4 件套受到伤害时获得 10 点生命护盾（{@code CatherineShield}），并使自身伤害 +15% 持续 5 回合、
 *       8 回合冷却（{@code CatherinePower} / {@code CatherineRageCooldown}）；逻辑入口见 {@code CatherineSet}。</li>
 * </ul>
 *
 * <p>获取途径：
 * <ul>
 *   <li>每两层（偶数层，非 Boss 层）全图随机掉落 1 张（Level.create → itemsToSpawn）；</li>
 *   <li>开宝箱 20% 概率与其他物品同时掉落（Heap.open）；</li>
 *   <li>打怪 8% 小概率掉落、Boss 必定掉落 1 张（Mob.rollToDropLoot）；</li>
 *   <li>商店 NPC 对话选择「购买意识」，两套各六张不同号位，每张 110 金币（WndBuyMemories）。</li>
 * </ul>
 *
 * <p>镶嵌在防具的「意识卡槽」（{@code BrokenSeal.memories[slot-1]}）中：每颗意识使英雄防御 +1
 * （Hero.drRoll 读取 {@code memoryCount()}）。
 */
public class Memory extends Item {

    public static final String SET_PATTON = "patton";
    public static final String SET_CATHERINE = "catherine";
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

    /** 用户 2026-12-28：按套装 + 号位换用对应的卡片像素画（items.png 最后一行：巴顿 496..501，凯瑟琳 502..507）。 */
    private void updateImage() {
        int idx = Math.max(1, Math.min(SLOTS, slot)) - 1;
        if (isSet(SET_CATHERINE)) {
            image = ItemSpriteSheet.CATHERINE_MEMORY_1 + idx;
        } else {
            image = ItemSpriteSheet.PATTON_MEMORY_1 + idx;
        }
    }

    /**
     * 详情窗「看高清大图」用的 asset 路径（用户 2026-12-28）。号位分组沿用参考图：
     * 1/4 -> art_1，2/5 -> art_2，3/6 -> art_3；巴顿 / 凯瑟琳各有 patton_art_* / catherine_art_* 三张。
     */
    public String artAsset() {
        int group = ((Math.max(1, Math.min(SLOTS, slot)) - 1) % 3) + 1;
        if (isSet(SET_PATTON)) return "patton_art_" + group + ".png";
        if (isSet(SET_CATHERINE)) return "catherine_art_" + group + ".png";
        return null;
    }

    /** 随机一张意识（套装巴顿/凯瑟琳各 50%，号位随机 1..6）。 */
    public static Memory randomCard() {
        String set = Random.Int(2) == 0 ? SET_PATTON : SET_CATHERINE;
        return new Memory(set, Random.Int(1, SLOTS + 1));
    }

    /** 指定号位的「巴顿」意识。 */
    public static Memory patton(int slot) {
        return new Memory(SET_PATTON, slot);
    }

    /** 指定号位的「凯瑟琳」意识。 */
    public static Memory catherine(int slot) {
        return new Memory(SET_CATHERINE, slot);
    }

    public boolean isSet(String setKey) {
        return set != null && set.equals(setKey);
    }

    /** 英雄防具的意识卡槽里已镶嵌的指定套装件数（0..6）。 */
    public static int count(Hero hero, String setKey) {
        if (hero == null || hero.belongings == null || hero.belongings.armor == null) return 0;
        BrokenSeal seal = hero.belongings.armor.checkSeal();
        return seal == null ? 0 : seal.countSet(setKey);
    }

    /** 英雄防具的意识卡槽里已镶嵌的「巴顿」件数（0..6）。 */
    public static int pattonCount(Hero hero) {
        return count(hero, SET_PATTON);
    }

    /** 英雄防具的意识卡槽里已镶嵌的「凯瑟琳」件数（0..6）。 */
    public static int catherineCount(Hero hero) {
        return count(hero, SET_CATHERINE);
    }

    @Override
    public String name() {
        return Messages.get(this, isSet(SET_CATHERINE) ? "name_catherine" : "name", slot);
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
        return Messages.get(this, isSet(SET_CATHERINE) ? "desc_catherine" : "desc");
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
        // 旧存档兼容：上一版测试名 "darwin" 映射为新套装 "catherine"
        if ("darwin".equals(set)) set = SET_CATHERINE;
        slot = bundle.contains(SLOT) ? bundle.getInt(SLOT) : 1;
        name = name();
        updateImage();
    }
}
