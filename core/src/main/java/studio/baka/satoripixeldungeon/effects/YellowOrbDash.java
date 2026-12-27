package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.ui.QuickSlotButton;

/**
 * 黄色信号球的“瞬身斩”位移（用户需求：使用黄球时移动到敌人的身后；如果敌人身后是墙，则与敌人交换位置；
 * 过程中要有移动动画 + 挥剑动画）。
 *
 * <p>触发：点击黄色信号球（散球/二连组/三连组都会）时由 {@code SignalOrbBar.OrbButton.onClick()}
 * 调用 {@link #use()}（与音频/粒子/剑气特效互相独立）。
 *
 * <p>规则：
 * <ul>
 *   <li>目标敌人：优先 {@code QuickSlotButton.lastTarget}（活着且在视野内）；否则选视野内距离自机最近的
 *       敌人（alignment == ENEMY）。没有可见敌人 → 不移动（黄球照样消耗，剑气/粒子照播）。</li>
 *   <li>身后格：自机 → 敌人方向（8 方向 sign(dx), sign(dy)）再越过敌人一格的格子。</li>
 *   <li>身后格可站立（在界内、非 solid、passable、无其他角色）→ 自机滑到身后格（敌人原地不动）。</li>
 *   <li>身后格是墙/不可站立/越界 → 与敌人<b>交换位置</b>（两者同时滑动到对方格子）。</li>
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

    /** 点击黄色信号球时调用：移动到敌人身后；身后不可站立则与敌人交换位置，全程带滑动 + 挥剑动画。 */
    public static void use() {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        final Hero hero = Dungeon.hero;
        if (!hero.isAlive() || !hero.ready) return;

        final Mob target = pickTarget(hero);
        if (target == null) return;

        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int hx = hero.pos % w, hy = hero.pos / w;
        int tx = target.pos % w, ty = target.pos / w;
        int dx = Integer.signum(tx - hx), dy = Integer.signum(ty - hy);
        if (dx == 0 && dy == 0) return;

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
        float dist = Dungeon.level.distance(heroFrom, enemyFrom);
        float dur = slideDuration(swap ? dist : Dungeon.level.distance(heroFrom, behind));

        if (swap) {
            // 敌人身后是墙/不可站立：与敌人交换位置（两者同时滑动到对方格子）
            hero.sprite.parent.add(new SwapSlide(hero, target, heroFrom, enemyFrom, dur));
        } else {
            // 正常：自机滑到敌人身后格（敌人不动）
            final int dest = behind;
            hero.sprite.parent.add(new Slide(hero.sprite, heroFrom, dest, dur, () -> {
                hero.move(dest);
                Dungeon.level.occupyCell(hero);
                Dungeon.observe();
                GameScene.updateFog();
                Camera.main.panFollow(hero.sprite, 20f);
                hero.spendAndNext(TIME_COST);
            }));
        }
    }

    /** 优先上次目标，否则视野内最近的敌人（alignment == ENEMY 且存活）。 */
    private static Mob pickTarget(Hero hero) {
        Char last = QuickSlotButton.lastTarget;
        if (last instanceof Mob && last.isAlive() && last.alignment == Char.Alignment.ENEMY
                && Dungeon.level.heroFOV[last.pos]) {
            return (Mob) last;
        }
        Mob best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
            if (!Dungeon.level.heroFOV[m.pos]) continue;
            int d = Dungeon.level.distance(hero.pos, m.pos);
            if (d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        return best;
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

    /** 交换滑动动画：自机与敌人同时滑到对方格子，完成后交换 pos 并结算回合。 */
    private static class SwapSlide extends Visual {
        private final Hero hero;
        private final Mob enemy;
        private final PointF hs, he, es, ee;
        private final float dur;
        private float passed = 0f;

        SwapSlide(Hero hero, Mob enemy, int heroPos, int enemyPos, float dur) {
            super(0, 0, 0, 0);
            this.hero = hero;
            this.enemy = enemy;
            this.hs = hero.sprite.worldToCamera(heroPos);
            this.he = hero.sprite.worldToCamera(enemyPos);
            this.es = enemy.sprite.worldToCamera(enemyPos);
            this.ee = enemy.sprite.worldToCamera(heroPos);
            this.dur = dur;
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
                hero.spendAndNext(TIME_COST);
            }
        }
    }
}
