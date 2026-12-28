package studio.baka.satoripixeldungeon.actors.buffs;

import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;
import studio.baka.satoripixeldungeon.ui.BuffIndicator;

/**
 * 「达尔文」4 件套的三色记录标记（用户 2026-12-28）。
 *
 * <p>规则：消除某一颜色（红/蓝/黄）信号球时记录该颜色的标记；三种颜色都被记录后，
 * 由 {@code DarwinSet} 以角色为中心释放直径 10 格冲击波（200% 伤害）并调用 {@link #clearMarks()} 刷新记录标记。
 * 剑意球（SignalOrbs.SWORD）不属于三色，不计入标记。
 *
 * <p>实现：挂在英雄身上的无到期 Buff（{@link #act()} 每回合 spend(TICK) 保持存活），
 * 用 3 位掩码保存记录（RED=1, BLUE=2, YELLOW=4），随存档保存；图标只在有标记时显示（MARK 染金）。
 * 入口：{@code DarwinSet.onOrbConsumed}；改色/数量看 {@link #bitForOrbColor(int)} 与 ALL。
 */
public class DarwinMarks extends Buff {

    public static final int RED_BIT = 1;
    public static final int BLUE_BIT = 2;
    public static final int YELLOW_BIT = 4;
    public static final int ALL = RED_BIT | BLUE_BIT | YELLOW_BIT;

    private static final String MARKS = "marks";

    private int marks = 0;

    {
        type = buffType.POSITIVE;
        announced = false;
    }

    public int marks() {
        return marks;
    }

    public boolean has(int bit) {
        return (marks & bit) != 0;
    }

    public void add(int bit) {
        marks |= bit;
    }

    public void clearMarks() {
        marks = 0;
    }

    public boolean isComplete() {
        return (marks & ALL) == ALL;
    }

    /** 信号球颜色 -> 记录位（红/蓝/黄；剑意球返回 0 表示不记录）。 */
    public static int bitForOrbColor(int color) {
        if (color == SignalOrbs.RED) return RED_BIT;
        if (color == SignalOrbs.BLUE) return BLUE_BIT;
        if (color == SignalOrbs.YELLOW) return YELLOW_BIT;
        return 0;
    }

    /** 获取（不存在则创建）英雄的记录标记 Buff。 */
    public static DarwinMarks get(Hero hero) {
        return hero == null ? null : Buff.affect(hero, DarwinMarks.class);
    }

    @Override
    public boolean act() {
        spend(TICK);
        return true;
    }

    @Override
    public int icon() {
        return marks == 0 ? BuffIndicator.NONE : BuffIndicator.MARK;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.tint(1f, 0.85f, 0.35f, 0.9f);
    }

    @Override
    public String toString() {
        return "达尔文·记录标记";
    }

    @Override
    public String desc() {
        StringBuilder sb = new StringBuilder("已记录：");
        if (marks == 0) {
            sb.append("无");
        } else {
            if (has(RED_BIT)) sb.append("红 ");
            if (has(BLUE_BIT)) sb.append("蓝 ");
            if (has(YELLOW_BIT)) sb.append("黄 ");
        }
        sb.append("（红/蓝/黄三色集齐后释放直径 10 格冲击波，200% 伤害并刷新标记）");
        return sb.toString();
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(MARKS, marks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        marks = bundle.getInt(MARKS);
    }
}
