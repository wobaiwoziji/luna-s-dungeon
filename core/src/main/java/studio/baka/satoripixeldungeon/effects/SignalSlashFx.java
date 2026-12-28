package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 黄色信号球点击特效（用户 2026-12-28 调整，参考录屏 屏幕录制 2026-12-27 114121.mp4）：
 * <b>由白色月牙刀光围成的一个椭圆鸟巢</b>——不是上一版的细线光环，而是多片月牙（signal_slash_wave.png）
 * 沿椭圆轨道首尾交叠排列，拼成一个“月牙围成的椭圆”，整体绕自机旋转。
 *
 * <p>实现：{@link #RINGS} 表定义 3 个椭圆环（rx/ry 半径、初始倾角、椭圆轴旋转速度、月牙沿椭圆的公转速度、
 * 延迟、时长）。每个环上均布 {@link #ARCS_PER_RING}=7 片 {@code signal_slash_wave.png}（96×40 白色月牙），
 * 每片位置 = 中心 + Rot(φ)·(rx·cos t, ry·sin t)，朝向沿椭圆法线向外（凸面朝外），所以 4 片月牙围起来
 * 正好是一个椭圆圈的月牙刀光；t 随时间增加 → 月牙沿椭圆滑动，φ 随时间增加 → 整个椭圆倾斜旋转，
 * 两者叠加形成旋转的“月牙型椭圆 / 鸟巢”。
 *
 * <p>全部纯白/冰白，不添加火花/星爆/杂项；加在 {@code GameScene.weaponLayer}。
 * 改法：改 RINGS 表（rx, ry, baseTilt, tiltSpeed, orbitSpeed, delay, life）；月牙片数改 ARCS_PER_RING；
 * 大小改 {@link #ARC_SCALE0}/{@link #ARC_SCALE1}；贴图用 D:\temp\luna-art\make_yellow_slash_fx.py 的
 * signal_slash_wave.png；预览脚本 D:\temp\luna-art\make_yellow_nest_preview.py。
 */
public class SignalSlashFx {

    /** 整体特效参考时长（秒）。 */
    public static final float DURATION = 1.0f;
    /** 每个椭圆环上的月牙数量（均布围成月牙椭圆圈）。用户 2026-12-28：构型对但月牙太多显乱 → 7 片/环 减到 4 片/环（3 环共 12 片）。 */
    public static final int ARCS_PER_RING = 4;
    /** 月牙缩放：出现时 0.28 → 0.13s 内长到 0.42（96px 宽 → 约 40px 长的月牙）。 */
    public static final float ARC_SCALE0 = 0.28f;
    public static final float ARC_SCALE1 = 0.42f;

    /**
     * 椭圆环列表：{ rx, ry, baseTiltDeg, tiltSpeedDegPerSec, orbitSpeedDegPerSec, delaySec, lifeSec }。
     * 3 个不同倾角/转向的月牙椭圆圈交叠旋转，形成鸟巢感。
     */
    private static final float[][] RINGS = {
            // rx,   ry,  baseTilt, tiltSpeed, orbitSpeed, delay, life
            // 用户 2026-12-28：42x11 的太扁了，“就刚刚那个还差不多”——恢复为 42x17 / 37x15 / 32x13 的倾斜旋转椭圆环。
            {42f, 17f, -8f, 120f, 110f, 0.00f, 0.95f},
            {37f, 15f, 52f, -150f, -95f, 0.03f, 0.90f},
            {32f, 13f, 108f, 170f, 130f, 0.05f, 0.86f},
    };

    /** 点击黄色信号球时调用：以自机为中心播放“月牙围成的旋转椭圆”。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : s.parent;
        if (layer == null) return;

        for (int ring = 0; ring < RINGS.length; ring++) {
            float[] r = RINGS[ring];
            for (int k = 0; k < ARCS_PER_RING; k++) {
                float t0 = (float) (Math.PI * 2 * k / ARCS_PER_RING);
                float delay = r[5] + 0.010f * k;
                layer.add(new CrescentArc(c.x, c.y + 1f, r[0], r[1], r[2], r[3], r[4], t0, delay, r[6]));
            }
        }
    }

    /**
     * 椭圆上的一片月牙：随椭圆一起倾斜旋转（φ = tilt + tiltSpeed*life）、沿椭圆公转
     * （t = t0 + orbitSpeed*life），朝向为椭圆法线向外（月牙凸面朝外），缩放 0.28→0.42，
     * 开头 0.07s 淡入、最后 40% 淡出。
     */
    private static class CrescentArc extends Image {
        private final float cx, cy, rx, ry, baseTilt, tiltSpeed, orbitSpeed, t0, lifeMax;
        private float delay, life = 0f;

        CrescentArc(float cx, float cy, float rx, float ry,
                    float baseTiltDeg, float tiltSpeedDeg, float orbitSpeedDeg,
                    float t0, float delay, float lifeMax) {
            super("signal_slash_wave.png");
            this.cx = cx;
            this.cy = cy;
            this.rx = rx;
            this.ry = ry;
            this.baseTilt = (float) Math.toRadians(baseTiltDeg);
            this.tiltSpeed = (float) Math.toRadians(tiltSpeedDeg);
            this.orbitSpeed = (float) Math.toRadians(orbitSpeedDeg);
            this.t0 = t0;
            this.delay = delay;
            this.lifeMax = lifeMax;
            origin.set(width / 2f, height / 2f);
            scale.set(ARC_SCALE0);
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
            if (life >= lifeMax) {
                killAndErase();
                return;
            }
            float p = life / lifeMax;
            // 椭圆轴倾角 φ 与月牙在椭圆上的位置角 t
            float phi = baseTilt + tiltSpeed * life;
            float t = t0 + orbitSpeed * life;
            float cphi = (float) Math.cos(phi), sphi = (float) Math.sin(phi);
            // 局部椭圆坐标（未旋转）
            float lx = (float) Math.cos(t) * rx;
            float ly = (float) Math.sin(t) * ry;
            // 旋转 φ 后的世界位置
            float px = cx + lx * cphi - ly * sphi;
            float py = cy + lx * sphi + ly * cphi;
            x = px - origin.x;
            y = py - origin.y;
            // 局部椭圆外法线方向 = (cos t / rx, sin t / ry)；旋转 φ 到世界坐标
            float nx = (float) Math.cos(t) / rx;
            float ny = (float) Math.sin(t) / ry;
            float wnx = nx * cphi - ny * sphi;
            float wny = nx * sphi + ny * cphi;
            // 纹理凸面朝上 (0,-1)：顺时针旋转 90° + 方向角 → 凸面指向椭圆外侧（月牙围绕椭圆排列）
            angle = 90f + (float) Math.toDegrees(Math.atan2(wny, wnx));
            // 缩放：0.28 → 0.42（前 0.13s 长出）
            float grow = Math.min(1f, life / 0.13f);
            scale.set(ARC_SCALE0 + (ARC_SCALE1 - ARC_SCALE0) * grow);
            // 淡入 / 淡出
            float a;
            if (life < 0.07f) {
                a = life / 0.07f;
            } else if (p <= 0.60f) {
                a = 1f;
            } else {
                a = Math.max(0f, 1f - (p - 0.60f) / 0.40f);
            }
            alpha(a);
        }
    }
}
