package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.levels.Terrain;
import studio.baka.satoripixeldungeon.mechanics.Ballistica;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;
import studio.baka.satoripixeldungeon.ui.QuickSlotButton;

/**
 * 红色信号球点击攻击特效（参考用户录屏 屏幕录制 2026-12-27 114313.mp4 的拔刀斩/剑气）：
 * 点击红球时在目标敌人处（没有可见敌人则在自机前方）爆发多段斩击 ——
 * 多方向白色斩击光束（带淡紫蓝辉光）、白/紫星爆闪光、猩红弧形剑气、白色/猩红/暗红火花，约 1 秒后消失。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 里点击的球是红色（散球/二连组/三连组都触发）时
 * 调用 {@link #show()}。纯视觉攻击特效（当前红球不造成伤害、不移动；要加伤害在 show 前按目标结算）。
 *
 * <p>素材（脚本 D:\temp\luna-art\make_red_slash_fx.py，全部在 android/src/main/assets/）：
 * <ul>
 *   <li>{@code signal_red_beam.png} 96×18 白色斩击光束（淡紫蓝辉光）：0°/90°/38°/-42° 四道 +
 *       延迟 0.22s 的大斜斩（38°，0.55→1.45 倍）+ 0.34s 的第二道横斩；每道 0.28~0.38s、延迟 0~0.34s；</li>
 *   <li>{@code signal_red_burst.png} 48×48 白/紫八芒星爆：中心延迟 0.12s（0.4→1.15 倍，0.34s，旋转 +30°/s），
 *       第二个延迟 0.32s 稍小并反向旋转；</li>
 *   <li>{@code signal_red_arc.png} 64×24 猩红弧斩：5 条不同角度（-50/20/70/130/200°），延迟 0.10~0.42s，
 *       0.45~0.60s 内放大淡出并缓慢沿角度方向外移；</li>
 *   <li>火花：30 颗 "spark_white.png" 染色（白 25% / 淡粉 0xFFD0D8 15% / 猩红 0xFF3B4E 35% /
 *       暗红 0xD0142E 15% / 深红 0x8E0A18 10%），0~0.55s 延迟，从中心向外喷。</li>
 * </ul>
 *
 * <p>目标选择与 YellowOrbDash 相同：优先 {@code QuickSlotButton.lastTarget}（活着、ENEMY、在 heroFOV 内），
 * 否则视野内最近 ENEMY 敌人；都没有则以自机面向方向前方 20px 为中心。全部加在 {@code GameScene.weaponLayer}
 * （世界坐标，角色/墙之上）。改法同 SignalSlashFx：时长/大小改 TimedFx 参数，形状改素材脚本。
 */
public class SignalRedSlashFx {

    /** 整体特效参考时长（秒）；最后一条红弧约 0.42+0.60=1.02s 结束。 */
    public static final float DURATION = 1.05f;

    /** 点击红色信号球时调用：在目标敌人处爆发斩击特效。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        CharSprite hs = hero.sprite;
        if (hs == null) return;

        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hs.parent;
        if (layer == null) return;

        float tx, ty;
        Mob target = pickTarget(hero);
        if (target != null) {
            PointF tc = DungeonTilemap.tileCenterToWorld(target.pos);
            tx = tc.x;
            ty = tc.y - 3f;
        } else {
            PointF c = hs.center();
            boolean left = hs.facingLeft();
            tx = c.x + (left ? -20f : 20f);
            ty = c.y - 2f;
        }

        // 1) 多方向白色斩击光束（淡紫蓝辉光）
        float[][] beams = {
                // angle, delay, dur, scale0, scale1, fadeStart
                {0f, 0.00f, 0.30f, 0.45f, 1.15f, 0.55f},
                {90f, 0.06f, 0.28f, 0.40f, 1.05f, 0.55f},
                {38f, 0.10f, 0.30f, 0.40f, 1.10f, 0.55f},
                {-42f, 0.14f, 0.30f, 0.40f, 1.05f, 0.55f},
                {38f, 0.22f, 0.38f, 0.55f, 1.45f, 0.62f},   // 大斜斩
                {0f, 0.34f, 0.30f, 0.60f, 1.30f, 0.58f},    // 第二道横斩
        };
        for (float[] b : beams) {
            layer.add(new TimedFx("signal_red_beam.png",
                    tx + Random.Float(-2f, 2f), ty + Random.Float(-2f, 2f),
                    b[1], b[2], b[3], b[4], b[0], b[5]));
        }

        // 2) 白/紫星爆闪光（两次）
        TimedFx burst1 = new TimedFx("signal_red_burst.png", tx, ty,
                0.12f, 0.34f, 0.40f, 1.15f, 0f, 0.35f);
        burst1.spin = 30f;
        layer.add(burst1);
        TimedFx burst2 = new TimedFx("signal_red_burst.png", tx - 4f, ty + 1f,
                0.32f, 0.30f, 0.50f, 1.00f, 22f, 0.35f);
        burst2.spin = -40f;
        layer.add(burst2);

        // 3) 猩红弧斩（5 条不同角度）
        float[] arcAngles = {-50f, 20f, 70f, 130f, 200f};
        float[] arcDelays = {0.10f, 0.16f, 0.22f, 0.30f, 0.42f};
        for (int i = 0; i < arcAngles.length; i++) {
            float rad = (float) Math.toRadians(arcAngles[i]);
            TimedFx arc = new TimedFx("signal_red_arc.png",
                    tx + Random.Float(-5f, 5f), ty + Random.Float(-5f, 5f),
                    arcDelays[i], 0.45f + (i % 2) * 0.15f, 0.60f, 1.25f, arcAngles[i], 0.20f);
            arc.vx = (float) Math.cos(rad) * 16f;
            arc.vy = (float) Math.sin(rad) * 16f;
            layer.add(arc);
        }

        // 4) 火花：白 / 淡粉 / 猩红 / 暗红 / 深红，从中心向外喷
        int[] cols = {0xFFFFFF, 0xFFD0D8, 0xFF3B4E, 0xD0142E, 0x8E0A18};
        float[] weights = {0.25f, 0.15f, 0.35f, 0.15f, 0.10f};
        int count = 30;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float sp = Random.Float(26f, 82f);
            float delay = Random.Float(0f, 0.55f);
            float vx = (float) Math.cos(ang) * sp;
            float vy = (float) Math.sin(ang) * sp * 0.8f - 8f;
            float pick = Random.Float();
            float acc = 0f;
            int col = cols[0];
            for (int c = 0; c < cols.length; c++) {
                acc += weights[c];
                if (pick <= acc) {
                    col = cols[c];
                    break;
                }
            }
            layer.add(new Spark(tx + Random.Float(-4f, 4f), ty + Random.Float(-4f, 4f),
                    vx, vy, Random.Float(0.25f, 0.55f), delay, col));
        }
    }

    /**
     * 优先上次目标，否则视野内最近的敌人（alignment == ENEMY 且存活）；红球特效/伤害结算与黄球瞬身都复用。
     * 目标可选条件：在 heroFOV 内，或虽然视线被关着的门挡住但自机→目标直线路径上除了门没有墙/其他阻挡
     * （修复“门后攻击不生效”：关门会挡住 FOV，以前直接跳过门后的敌人）。
     */
    public static Mob pickTarget(Hero hero) {
        Char last = QuickSlotButton.lastTarget;
        if (last instanceof Mob && isTargetable(hero, (Mob) last)) {
            return (Mob) last;
        }
        Mob best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (!isTargetable(hero, m)) continue;
            int d = Dungeon.level.distance(hero.pos, m.pos);
            if (d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        return best;
    }

    /** 是否可作为目标：存活 ENEMY + 在视野内，或中间只隔了关着的门（直线路径上无墙/其他阻挡）。 */
    public static boolean isTargetable(Hero hero, Mob m) {
        if (hero == null || m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) return false;
        if (Dungeon.level.heroFOV[m.pos]) return true;
        return visibleThroughDoor(hero.pos, m.pos);
    }

    /**
     * 自机格到目标格的直线路径（Ballistica.WONT_STOP）：允许中间格是关着的门（Terrain.DOOR，它同时是
     * LOS_BLOCKING + SOLID，会挡住 FOV 但按需求应该能攻击门后的敌人）；遇到墙/其他 solid/不可通行格则判定不可见。
     */
    private static boolean visibleThroughDoor(int from, int to) {
        Ballistica line = new Ballistica(from, to, Ballistica.WONT_STOP);
        for (int i = 1; i < line.path.size(); i++) {
            int c = line.path.get(i);
            if (c == to) break;
            if (c == from) continue;
            if (Dungeon.level.map[c] == Terrain.DOOR) continue;      // 关着的门：允许穿过
            if (Dungeon.level.solid[c] || !Dungeon.level.passable[c]) return false;   // 墙/书柜等：挡住
        }
        return true;
    }

    /** 通用延迟定时特效（与 SignalSlashFx.TimedFx 相同）：延迟后出现，ease-out 放大，后段淡出。 */
    private static class TimedFx extends Image {
        private float delay;
        private final float dur, s0, s1, rotDeg, fadeStart;
        private final float baseX, baseY;
        private float life = 0f;
        float vx = 0f, vy = 0f;
        float spin = 0f;

        TimedFx(String tex, float cx, float cy, float delay, float dur,
                float s0, float s1, float rotDeg, float fadeStart) {
            super(tex);
            this.delay = delay;
            this.dur = dur;
            this.s0 = s0;
            this.s1 = s1;
            this.rotDeg = rotDeg;
            this.fadeStart = fadeStart;
            this.baseX = cx;
            this.baseY = cy;
            origin.set(width / 2f, height / 2f);
            x = cx - origin.x;
            y = cy - origin.y;
            angle = rotDeg;
            scale.set(s0);
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = 1f - (1f - p) * (1f - p);
            float s = s0 + (s1 - s0) * e;
            scale.set(s);
            angle = rotDeg + spin * life;
            x = baseX + vx * life - origin.x;
            y = baseY + vy * life - origin.y;
            float a;
            if (fadeStart <= 0f) {
                a = 1f - p;
            } else if (p <= fadeStart) {
                a = 1f;
            } else {
                a = 1f - (p - fadeStart) / (1f - fadeStart);
            }
            alpha(Math.max(0f, a));
        }
    }

    /** 带延迟的染色火花粒子（"spark_white.png" + hardlight）。 */
    private static class Spark extends Image {
        private final float vx, vy, maxLife;
        private float delay;
        private float life = 0f;

        Spark(float x, float y, float vx, float vy, float maxLife, float delay, int color) {
            super("spark_white.png");
            if (color != 0xFFFFFF) hardlight(color);
            origin.set(width / 2f, height / 2f);
            this.x = x - width / 2f;
            this.y = y - height / 2f;
            this.vx = vx;
            this.vy = vy;
            this.maxLife = maxLife;
            this.delay = delay;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= maxLife) {
                killAndErase();
                return;
            }
            float p = life / maxLife;
            x += vx * Game.elapsed;
            y += vy * Game.elapsed;
            alpha(1f - p * p);
            float s = 1f - 0.55f * p;
            scale.set(s, s);
        }
    }
}
