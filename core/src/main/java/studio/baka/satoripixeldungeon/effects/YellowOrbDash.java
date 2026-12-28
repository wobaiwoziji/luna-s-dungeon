package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.CatherineSet;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SignalRedSlashFx;
import studio.baka.satoripixeldungeon.mechanics.Ballistica;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.ui.QuickSlotButton;

import java.util.ArrayList;
import java.util.List;

/**
 * 黄色信号球的“瞬身斩”位移（用户需求：使用黄球时移动到敌人的身后；如果敌人身后是墙，则与敌人交换位置；
 * 过程中要有移动动画 + 挥剑动画）。
 *
 * <p>触发：点击黄色信号球（散球/二连组/三连组都会）时由 {@code SignalOrbBar.OrbButton.onClick()}
 * 调用 {@link #use()}（与音频/粒子/剑气特效互相独立）。
 *
 * <p>规则：
 * <ul>
 *   <li>目标敌人（攻击范围 = {@link #ATTACK_RANGE} 5 格）：优先 {@code QuickSlotButton.lastTarget}
 *       （活着、在视野内且距离 ≤ 5）；否则选视野内距离自机最近且 ≤ 5 格的 ENEMY 敌人。
 *       5 格内没有可见敌人 → 不移动（黄球照样消耗，剑气/粒子照播）。</li>
 *   <li>身后格：自机 → 敌人方向（8 方向 sign(dx), sign(dy)）再越过敌人一格的格子。</li>
 *   <li>身后格可站立（在界内、非 solid、passable、无其他角色）→ 自机滑到身后格（敌人原地不动）。</li>
 *   <li>身后格是墙/不可站立/越界 → 与敌人<b>交换位置</b>（两者同时滑动到对方格子）。</li>
 *   <li>凯瑟琳 2 件套：三消（consumed == 3）时，在 {@link #damageVictims} 伤害循环前对全部沿途目标调用
 *       {@code CatherineSet.tryDefenseDown(hero, victims)}（防御 -20%，持续 8 回合、全局 10 回合冷却）。</li>
 * </ul>
 *
 * <p>动画：
 * <ul>
 *   <li>移动：{@link Slide}（自机从旧格平滑滑到身后格，smoothstep 缓动，时长
 *       clamp(距离*0.055s, 0.18s, 0.34s)）；交换时用 {@link SwapSlide} 让自机和敌人同时滑向对方格子。</li>
 *   <li>挥剑：调用 {@code hero.sprite.attack(target.pos, callback)} —— 播放英雄攻击帧（5 帧 0.33s）并触发
 *       {@code HeroSprite.showWeapon} 的 8 方向武器挥砍弧（阿尔法红剑 + 刀尖火花）；因为走的是带 callback 的
 *       重载，完成时只回调 {@code idle()}，<b>不会</b>调 {@code Hero.onAttackComplete()}，所以不造成伤害，
 *       纯位移 + 演出（若以后要加伤害，改这里为真正的攻击流程）。</li>
 *   <li>完成：滑到位后更新 {@code hero.move(dest)} / 交换双方 pos、occupyCell、Dungeon.observe()、
 *       GameScene.updateFog()、镜头跟随，再 {@code hero.spendAndNext(1f)} 消耗 1 回合。</li>
 * </ul>
 * 时长/距离系数：{@link #SLIDE_PER_TILE}/{@link #SLIDE_MIN}/{@link #SLIDE_MAX}；回合消耗 {@link #TIME_COST}。
 */
public class YellowOrbDash {

    private static final float TIME_COST = 1f;
    private static final float SLIDE_PER_TILE = 0.055f;
    private static final float SLIDE_MIN = 0.18f;
    private static final float SLIDE_MAX = 0.34f;

    /**
     * 黄球路径伤害百分比：按消球数 1/2/3 -> 每次消耗为 250%（原版）；用户要求数值改为原来的三分之一：
     * 1/2/3 消 = 83.33% / 166.67% / 250%（即 2.5f / 3f 每次消耗，合计为原 250/500/750 的 1/3）。
     */
    public static final float PCT_PER_ORB = 2.5f / 3f;

    /** 黄球攻击范围（用户需求）：只能选中与自机距离 ≤ 5 格的可见 ENEMY 敌人作为突击目标（5 格）。 */
    public static final int ATTACK_RANGE = 5;

    /**
     * 点击黄色信号球时调用：移动到敌人身后；身后不可站立则与敌人交换位置，全程带滑动 + 挥剑动画。
     *
     * 机制（用户需求）：向前突击并穿过途径的敌人，对沿途所有目标造成按消球数的伤害
     * 83.33% / 166.67% / 250%（原 250%/500%/750% 的三分之一；基础 = hero.damageRoll()，
     * 每次消耗 = base * consumed * (2.5/3)，四舍五入、base&gt;0 时最低 1）。
     * 位移结束时（SwapSlide/Slide 到位后）才结算路径伤害，再 spendAndNext 扣回合。
     *
     * @param consumed 本次点击消耗的黄球数（1/2/3）
     * @return true = 已启动位移动画（回合消耗由动画完成后的 hero.spendAndNext(TIME_COST) 结算）；
     *         false = 没有可位移目标（或英雄未就绪）未启动动画（调用方 SignalOrbBar 负责立即消耗 1 回合）。
     */
    public static boolean use(int consumed) {
        if (Dungeon.hero == null || Dungeon.level == null) return false;
        final Hero hero = Dungeon.hero;
        if (!hero.isAlive() || !hero.ready) return false;

        final Mob target = pickTarget(hero);
        if (target == null) return false;

        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int hx = hero.pos % w, hy = hero.pos / w;
        int tx = target.pos % w, ty = target.pos / w;
        int dx = Integer.signum(tx - hx), dy = Integer.signum(ty - hy);
        if (dx == 0 && dy == 0) return false;

        int bx = tx + dx, by = ty + dy;
        int behind = (bx >= 0 && bx < w && by >= 0 && by < h) ? by * w + bx : -1;
        boolean swap = behind < 0
                || Dungeon.level.solid[behind]
                || !Dungeon.level.passable[behind]
                || Actor.findChar(behind) != null;

        hero.busy();

        // 挥剑动画：HeroSprite.attack(cell, callback) 播放攻击帧 + 8 方向武器挥砍（showWeapon），
        // 不会触发 onAttackComplete（不造成伤害）；结束后回到 idle。
        hero.sprite.attack(target.pos, () -> hero.sprite.idle());

        final int heroFrom = hero.pos;
        final int enemyFrom = target.pos;
        final int destCell = swap ? enemyFrom : behind;
        // 沿途目标（自机→落点直线，含被穿过的敌人/主目标），伤害等滑到位/交换完成后再结算
        final List<Char> victims = collectPathTargets(hero, heroFrom, destCell, target);
        final int consumedOrbs = consumed;
        float dist = Dungeon.level.distance(heroFrom, enemyFrom);
        float dur = slideDuration(swap ? dist : Dungeon.level.distance(heroFrom, behind));

        if (swap) {
            // 敌人身后是墙/不可站立：与敌人交换位置（两者同时滑动到对方格子）
            hero.sprite.parent.add(new SwapSlide(hero, target, heroFrom, enemyFrom, dur, victims, consumedOrbs));
        } else {
            // 正常：自机滑到敌人身后格（敌人不动）
            final int dest = behind;
            hero.sprite.parent.add(new Slide(hero.sprite, heroFrom, dest, dur, () -> {
                hero.move(dest);
                Dungeon.level.occupyCell(hero);
                Dungeon.observe();
                GameScene.updateFog();
                Camera.main.panFollow(hero.sprite, 20f);
                damageVictims(hero, consumedOrbs, victims);
                hero.spendAndNext(TIME_COST);
            }));
        }
        return true;
    }

    /** 收集从 from 到 to 直线路径（含 to）上的存活 ENEMY 怪物，并保证主目标一定在列表里（去重）。 */
    private static List<Char> collectPathTargets(Hero hero, int from, int to, Mob primary) {
        List<Char> list = new ArrayList<>();
        Ballistica line = new Ballistica(from, to, Ballistica.WONT_STOP);
        int endIdx = line.path.indexOf(to);
        if (endIdx < 0) endIdx = line.path.size() - 1;
        for (int i = 1; i <= endIdx; i++) {
            int cell = line.path.get(i);
            Char ch = Actor.findChar(cell);
            if (ch != null && ch != hero && ch.alignment == Char.Alignment.ENEMY
                    && ch.isAlive() && !list.contains(ch)) {
                list.add(ch);
            }
        }
        if (primary != null && primary.isAlive() && primary.alignment == Char.Alignment.ENEMY
                && !list.contains(primary)) {
            list.add(primary);
        }
        return list;
    }

    /** 结算黄球路径伤害：按 consumed 1/2/3 -> 83.33%/166.67%/250% * hero.damageRoll()，对每个沿途目标伤害一次。 */
    private static void damageVictims(Hero hero, int consumed, List<Char> victims) {
        if (hero == null || victims == null || victims.isEmpty()) return;
        int base = hero.damageRoll();
        if (base < 0) base = 0;
        float pct = Math.max(1, Math.min(3, consumed)) * PCT_PER_ORB;
        int dmg = base <= 0 ? 0 : Math.max(1, Math.round(base * pct));
        // 用户 2026-12-28：「凯瑟琳」2 件套：黄球 3 消对沿途全部目标施加破防（防御 -20%，8 回合，10 回合冷却）
        if (consumed >= 3) CatherineSet.tryDefenseDown(hero, victims);
        for (Char ch : victims) {
            if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
                ch.damage(dmg, hero);
            }
        }
    }

    /** 优先上次目标，否则最近的可见敌人；范围限制为 {@link #ATTACK_RANGE}=5 格（复用 SignalRedSlashFx.pickTarget）。 */
    private static Mob pickTarget(Hero hero) {
        return SignalRedSlashFx.pickTarget(hero, ATTACK_RANGE);
    }

    private static float slideDuration(float dist) {
        return Math.max(SLIDE_MIN, Math.min(SLIDE_MAX, dist * SLIDE_PER_TILE));
    }

    /** 单向滑动动画：把 sprite 从 from 格平滑滑到 to 格（smoothstep 缓动），到位后回调。 */
    private static class Slide extends Visual {
        private final CharSprite sprite;
        private final PointF start, end;
        private final float dur;
        private final Callback done;
        private float passed = 0f;
        private boolean finished = false;

        Slide(CharSprite sprite, int from, int to, float dur, Callback done) {
            super(0, 0, 0, 0);
            this.sprite = sprite;
            this.start = sprite.worldToCamera(from);
            this.end = sprite.worldToCamera(to);
            this.dur = dur;
            this.done = done;
        }

        @Override
        public void update() {
            super.update();
            if (finished) return;
            passed += Game.elapsed;
            if (passed < dur) {
                float t = passed / dur;
                float e = t * t * (3f - 2f * t);
                sprite.x = start.x + (end.x - start.x) * e;
                sprite.y = start.y + (end.y - start.y) * e;
            } else {
                sprite.point(end);
                finished = true;
                killAndErase();
                done.call();
            }
        }
    }

    /** 交换滑动动画：自机与敌人同时滑到对方格子，完成后交换 pos、结算路径伤害并结算回合。 */
    private static class SwapSlide extends Visual {
        private final Hero hero;
        private final Mob enemy;
        private final PointF hs, he, es, ee;
        private final float dur;
        private final List<Char> victims;
        private final int consumed;
        private float passed = 0f;

        SwapSlide(Hero hero, Mob enemy, int heroPos, int enemyPos, float dur,
                  List<Char> victims, int consumed) {
            super(0, 0, 0, 0);
            this.hero = hero;
            this.enemy = enemy;
            this.hs = hero.sprite.worldToCamera(heroPos);
            this.he = hero.sprite.worldToCamera(enemyPos);
            this.es = enemy.sprite.worldToCamera(enemyPos);
            this.ee = enemy.sprite.worldToCamera(heroPos);
            this.dur = dur;
            this.victims = victims;
            this.consumed = consumed;
        }

        @Override
        public void update() {
            super.update();
            passed += Game.elapsed;
            if (passed < dur) {
                float t = passed / dur;
                float e = t * t * (3f - 2f * t);
                hero.sprite.x = hs.x + (he.x - hs.x) * e;
                hero.sprite.y = hs.y + (he.y - hs.y) * e;
                enemy.sprite.x = es.x + (ee.x - es.x) * e;
                enemy.sprite.y = es.y + (ee.y - es.y) * e;
            } else {
                hero.sprite.point(he);
                enemy.sprite.point(ee);
                killAndErase();
                int hp = hero.pos;
                int ep = enemy.pos;
                hero.move(ep);      // 自机 -> 敌人原格
                enemy.move(hp);     // 敌人 -> 自机原格
                Dungeon.observe();
                GameScene.updateFog();
                Camera.main.panFollow(hero.sprite, 20f);
                damageVictims(hero, consumed, victims);
                hero.spendAndNext(TIME_COST);
            }
        }
    }
}
