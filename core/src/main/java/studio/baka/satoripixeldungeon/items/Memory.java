package studio.baka.satoripixeldungeon.items;

import studio.baka.satoripixeldungeon.messages.Messages;
import studio.baka.satoripixeldungeon.sprites.ItemSpriteSheet;

/**
 * 「意识」道具（用户 2026-12-28）：战双风格的意识芯片，可在装有「意识卡槽」的防具上通过
 * 护甲界面「搭配意识」按钮打开 2×3（6 格）意识槽，把捡到的意识镶嵌进去。
 *
 * <p>每镶嵌 1 颗意识：攻击伤害 +1（见 Hero.damageRoll 累加 armor.checkSeal().memoryCount()）。
 * 意识由敌人掉落（Mob.rollToDropLoot 15% 概率），也可通过调试修改器「获得意识」测试。
 * 镶嵌后存放在 BrokenSeal.memories[6]，随护甲/意识卡槽一起存档、转移；卸下时回到背包（满则掉地上）。
 */
public class Memory extends Item {

    {
        image = ItemSpriteSheet.STYLUS;
        stackable = false;
        unique = false;
        bones = false;
        cursedKnown = levelKnown = true;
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
        return 60;
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc");
    }
}
