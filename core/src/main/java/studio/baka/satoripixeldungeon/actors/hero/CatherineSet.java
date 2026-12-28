package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.CatherineDefenseCooldown;
import studio.baka.satoripixeldungeon.actors.buffs.CatherineDefenseDown;
import studio.baka.satoripixeldungeon.actors.buffs.CatherinePower;
import studio.baka.satoripixeldungeon.actors.buffs.CatherineRageCooldown;
import studio.baka.satoripixeldungeon.actors.buffs.CatherineShield;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SignalRedSlashFx;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.utils.GLog;

import java.util.Collection;
import java.util.Collections;

/**
 * 「凯瑟琳」套装的战斗逻辑（用户 2026-12-28）。
 *
 * <p>【规则】
 * <ul>
 *   <li>2 件套：3 消技能使目标防御降低 20%（{@link CatherineDefenseDown}，受到的伤害 ×1.2），持续
 *       {@link #DEFENSE_DOWN_TURNS}=8 回合；全局冷却 {@link #DEFENSE_COOLDOWN_TURNS}=10 回合
 *       （英雄身上挂 {@link CatherineDefenseCooldown}）。一次 3 消命中多个目标（红球范围内 / 黄球沿途）则全部施加。
 *       入口：红球 {@code RedOrbAttack.use}、黄球 {@code YellowOrbDash.damageVictims}、剑意 {@code SwordIntent.attack}
 *       在 consumed==3 时对伤害目标调用 {@link #tryDefenseDown}；蓝球三消没有直接目标，由 {@code SignalOrbBar}
 *       调 {@link #onBlueTriple} 选 5 格内最近可见敌人作为目标。</li>
 *   <li>4 件套：受到伤害时获得 {@link #SHIELD_AMOUNT}=10 点生命护盾（{@link CatherineShield}），
 *       并使自身伤害提高 {@link #RAGE_BONUS}=15%（{@link CatherinePower}），持续 {@link #RAGE_TURNS}=5 回合；
 *       全局冷却 {@link #RAGE_COOLDOWN_TURNS}=8 回合（英雄身上挂 {@link CatherineRageCooldown}）。
 *       入口：{@code Hero.damage} 在 {@code super.damage} 后调用 {@link #onHeroDamaged}（仅 dmg&gt;0、存活、非饥饿伤害）。</li>
 * </ul>
 *
 * <p>怎么改：数值都在下方常量；冷却/持续时间用 Buff.prolong 设置；伤害乘算分别在 {@code Char.damage}
 * （破防 ×1.2）与 {@code Hero.damageRoll}（增伤 ×1.15）。
 */
public class CatherineSet {

    /** 2 件套破防：目标防御 -20%（受伤 ×1.2）。 */
    public static final float DEFENSE_DOWN_PCT = 0.20f;
    /** 2 件套破防持续回合。 */
    public static final float DEFENSE_DOWN_TURNS = 8f;
    /** 2 件套破防冷却回合（英雄全局冷却）。 */
    public static final float DEFENSE_COOLDOWN_TURNS = 10f;

    /** 4 件套护盾：10 点生命护盾。 */
    public static final int SHIELD_AMOUNT = 10;
    /** 4 件套增伤：自身伤害 +15%。 */
    public static final float RAGE_BONUS = 0.15f;
    /** 4 件套增伤持续回合。 */
    public static final float RAGE_TURNS = 5f;
    /** 4 件套冷却回合。 */
    public static final float RAGE_COOLDOWN_TURNS = 8f;

    /**
     * 2 件套：3 消技能命中目标时调用。若英雄已装备 ≥2 件凯瑟琳且破防冷却已结束，
     * 对传入的所有存活 ENEMY 目标施加 8 回合破防并进入 10 回合冷却。
     */
    public static void tryDefenseDown(Hero hero, Collection<? extends Char> targets) {
        if (hero == null || targets == null || targets.isEmpty()) return;
        if (Memory.catherineCount(hero) < 2) return;
        if (hero.buff(CatherineDefenseCooldown.class) != null) return;

        int applied = 0;
        for (Char t : targets) {
            if (t == null || !t.isAlive() || t.alignment != Char.Alignment.ENEMY) continue;
            Buff.prolong(t, CatherineDefenseDown.class, DEFENSE_DOWN_TURNS);
            if (t.sprite != null) t.sprite.flash();
            applied++;
        }
        if (applied <= 0) return;

        Buff.prolong(hero, CatherineDefenseCooldown.class, DEFENSE_COOLDOWN_TURNS);
        GLog.p("凯瑟琳 2 件套：目标防御 -20%（" + (int) DEFENSE_DOWN_TURNS + " 回合）");
        playPulseFx(hero, 0xFFD070);
    }

    /** 蓝球三消（SignalBoost 类技能）没有直接伤害目标：取 5 格内最近可见敌人作为破防目标。 */
    public static void onBlueTriple(Hero hero) {
        if (hero == null || Dungeon.level == null) return;
        Mob target = SignalRedSlashFx.pickTarget(hero, 5);
        if (target == null) return;
        tryDefenseDown(hero, Collections.singletonList(target));
    }

    /** 4 件套：英雄受到伤害后调用（由 Hero.damage 在结算伤害后触发）。 */
    public static void onHeroDamaged(Hero hero) {
        if (hero == null || !hero.isAlive()) return;
        if (Memory.catherineCount(hero) < 4) return;
        if (hero.buff(CatherineRageCooldown.class) != null) return;

        CatherineShield shield = Buff.affect(hero, CatherineShield.class);
        shield.incShield(SHIELD_AMOUNT);
        Buff.prolong(hero, CatherinePower.class, RAGE_TURNS);
        Buff.prolong(hero, CatherineRageCooldown.class, RAGE_COOLDOWN_TURNS);
        GLog.p("凯瑟琳 4 件套：获得 " + SHIELD_AMOUNT + " 点护盾，自身伤害 +"
                + Math.round(RAGE_BONUS * 100f) + "%（" + (int) RAGE_TURNS + " 回合）");
        playPulseFx(hero, 0xFFF0B0);
    }

    /** 触发提示光环：自机处一圈金/白色细月牙扩散淡出（约 0.35s，weaponLayer）。 */
    private static void playPulseFx(Hero hero, int color) {
        if (hero == null || hero.sprite == null) return;
        PointF c = hero.sprite.center();
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hero.sprite.parent;
        if (layer == null) return;
        layer.add(new PulseFx(c.x, c.y, color));
    }

    /** 扩散 + 淡出光环。 */
    private static class PulseFx extends Image {
        private static final float DUR = 0.35f;
        private final float cx, cy;
        private float life = 0f;

        PulseFx(float cx, float cy, int color) {
            super("signal_slash_wave.png");
            if (color != 0xFFFFFF) hardlight(color);
            this.cx = cx;
            this.cy = cy;
            origin.set(width / 2f, height / 2f);
            x = cx - width / 2f;
            y = cy - height / 2f;
            scale.set(0.35f);
            alpha(0.9f);
        }

        @Override
        public void update() {
            super.update();
            life += Game.elapsed;
            float p = Math.min(1f, life / DUR);
            float e = 1f - (1f - p) * (1f - p);
            scale.set(0.35f + 0.65f * e);
            x = cx - width * scale.x / 2f;
            y = cy - height * scale.y / 2f;
            alpha(0.9f * (1f - p));
            if (life >= DUR) killAndErase();
        }
    }
}
