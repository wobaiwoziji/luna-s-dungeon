package studio.baka.satoripixeldungeon.actors.hero;

import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.buffs.Adrenaline;
import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.FrederickBoost;
import studio.baka.satoripixeldungeon.actors.buffs.FrederickGuard;
import studio.baka.satoripixeldungeon.actors.buffs.FrederickGuardCooldown;
import studio.baka.satoripixeldungeon.actors.buffs.Slow;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.utils.GLog;
import com.watabou.utils.Random;

/**
 * 「腓特烈」套装的战斗逻辑（用户 2026-12-28 第四套，与巴顿/达尔文/凯瑟琳并存）。
 *
 * <p>【规则】
 * <ul>
 *   <li>2 件套：每次闪避获得 {@link #BOOST_PCT}=5% 额外伤害加成（{@link FrederickBoost}，最多 3 层），
 *       持续 {@link #BOOST_TURNS}=5 回合，重复触发刷新持续时间；每次闪避另有
 *       {@link #ADRENALINE_CHANCE}=15% 概率获得二倍速（{@link Adrenaline}）5 回合。</li>
 *   <li>4 件套：闪避时（全局冷却 {@link #GUARD_COOLDOWN_TURNS}=8 回合，英雄身上挂
 *       {@link FrederickGuardCooldown}）使全场存活敌人速度减半（复用 {@link Slow}，持续
 *       {@link #GUARD_TURNS}=4 回合），并使自身在持续时间内对来自敌人的伤害减免
 *       {@link #DAMAGE_REDUCTION}=15%（{@link FrederickGuard}，4 回合）；同一次闪避也会触发 2 件套的 5% 加成。</li>
 * </ul>
 *
 * <p>入口：{@code Char.hit(attacker, defender, magic)} 判定未命中且 defender 为英雄时调用
 * {@link #onHeroDodged(Hero)}；伤害减免在 {@code Hero.damage} 中对敌人来源乘算；增伤在
 * {@code Hero.damageRoll()} 中乘算。
 */
public class FrederickSet {

    /** 2 件套：每次闪避的额外伤害加成 5%。 */
    public static final float BOOST_PCT = 0.05f;
    /** 2 件套：增伤持续 5 回合。 */
    public static final float BOOST_TURNS = 5f;
    /** 2 件套：闪避时 15% 概率获得二倍速。 */
    public static final float ADRENALINE_CHANCE = 0.15f;
    /** 2 件套：二倍速持续 5 回合。 */
    public static final float ADRENALINE_TURNS = 5f;

    /** 4 件套：来自敌人的伤害减免 15%。 */
    public static final float DAMAGE_REDUCTION = 0.15f;
    /** 4 件套：减伤与全场减速持续 4 回合。 */
    public static final float GUARD_TURNS = 4f;
    /** 4 件套：冷却 8 回合。 */
    public static final float GUARD_COOLDOWN_TURNS = 8f;

    /** 英雄闪避时调用（由 Char.hit 在未命中判定处触发）。 */
    public static void onHeroDodged(Hero hero) {
        if (hero == null || !hero.isAlive()) return;
        int count = Memory.frederickCount(hero);
        if (count < 2) return;

        // 2 件套：闪避叠层（+5%/层，最多 3 层，5 回合，刷新持续时间）
        FrederickBoost.onDodge(hero);

        // 2 件套：15% 概率获得二倍速 5 回合（沿用游戏内 Adrenaline 二倍速实现）
        if (Random.Float() < ADRENALINE_CHANCE) {
            Buff.prolong(hero, Adrenaline.class, ADRENALINE_TURNS);
            GLog.p("腓特烈 2 件套：获得二倍速（" + (int) ADRENALINE_TURNS + " 回合）");
        }

        // 4 件套：全局 8 回合冷却；触发时全场敌人速度减半 4 回合 + 自身对敌减伤 15% 4 回合
        if (count < 4) return;
        if (hero.buff(FrederickGuardCooldown.class) != null) return;

        int slowed = slowAllEnemies(GUARD_TURNS);
        Buff.prolong(hero, FrederickGuard.class, GUARD_TURNS);
        Buff.prolong(hero, FrederickGuardCooldown.class, GUARD_COOLDOWN_TURNS);
        GLog.p("腓特烈 4 件套：全场 " + slowed + " 个敌人速度减半（" + (int) GUARD_TURNS
                + " 回合），自身对敌减伤 " + Math.round(DAMAGE_REDUCTION * 100f) + "%（"
                + (int) GUARD_TURNS + " 回合）");
    }

    /** 对全场存活敌人施加 Slow（{@code Char.spend} 中 timeScale ×0.5），返回命中敌人数。 */
    private static int slowAllEnemies(float turns) {
        int n = 0;
        if (Dungeon.level == null || Dungeon.level.mobs == null) return 0;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
            Buff.prolong(m, Slow.class, turns);
            if (m.sprite != null) m.sprite.flash();
            n++;
        }
        return n;
    }
}
