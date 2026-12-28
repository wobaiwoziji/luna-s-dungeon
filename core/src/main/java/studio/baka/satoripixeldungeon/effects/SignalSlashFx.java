package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 黄色信号球点击特效（用户 2026-12-28 重做，参考录屏 屏幕录制 2026-12-27 114121.mp4）：
 * 以自机为中心，几条细白色椭圆光环（刀光轨迹）像陀螺仪/鸟巢一样倾斜、交叠并旋转，最后淡出。
 *
 * <p>视频里黄球释放时不是一堆月牙/星爆/火花，而是数条光滑的白色椭圆环在角色周围交错旋转
 * （横椭圆为主，不同倾角、不同转向与转速，彼此交叉形成“鸟巢”）。这里用
 * {@code signal_slash_ring.png}（96×96 细白环，环半径 44px）做非等比缩放成椭圆
 * （scale.x = rx/44、scale.y = ry/44）再按角度旋转（watabou 矩阵顺序 rotate → scale，所以
 * 椭圆轴随 angle 一起旋转）。
 *
 * <p>旧版所有内容（扩散环、多道月牙、星爆、细弧、26 颗火花；以及上一版 10 片月牙轨道）已全部删除。
 *
 * <p>参数（{@link #show()} 里 RINGS 数组：rx, ry, baseRot, spinDeg, delay, life）：
 * 椭圆长/短半径 px、初始倾角°、旋转角速度°/s（正=顺时针）、延迟 s、单环时长 s。
 * 改法：改 RINGS 表；总时长改 {@link #DURATION}（≥ 最大 delay+life）；贴图改 make_yellow_slash_fx.py 的
 * signal_slash_ring.png；预览脚本 D:\temp\luna-art\make_yellow_nest_preview.py。
 */
public class SignalSlashFx {

    /** 整体特效参考时长（秒）。 */
    public static final float DURATION = 1.0f;

    /**
     * 椭圆光环列表：{ rx, ry, baseRotDeg, spinDegPerSec, delaySec, lifeSec }。
     * 横椭圆 rx > ry；倾斜角与正反旋转各不相同，交叠成旋转的鸟巢/陀螺仪状光环。
     */
    private static final float[][] RINGS = {
            // rx,   ry,   baseRot, spin,  delay, life
            {40f, 16f, -18f, 220f, 0.00f, 0.95f},
            {36f, 14f, 24f, -260f, 0.03f, 0.92f},
            {43f, 17f, 68f, 180f, 0.05f, 0.90f},
            {30f, 12f, -56f, -300f, 0.04f, 0.88f},
            {37f, 15f, 118f, 240f, 0.06f, 0.86f},
    };

    /** 点击黄色信号球时调用：以自机为中心播放旋转的白色椭圆鸟巢光环。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : s.parent;
        if (layer == null) return;

        for (float[] r : RINGS) {
            layer.add(new EllipseRing(c.x, c.y + 1f, r[0], r[1], r[2], r[3], r[4], r[5]));
        }
    }

    /**
     * 单个白色椭圆光环：围绕中心旋转（angle = baseRot + spin*life），同时从 0.55 倍 ease-out 展开到
     * 1.10 倍，开头 0.07s 淡入、最后 40% 淡出，life 结束自毁。
     */
    private static class EllipseRing extends Image {
        /** signal_slash_ring.png 的环半径（96px 贴图，环在 r=44px）。 */
        private static final float TEX_RING_RADIUS = 44f;

        private final float cx, cy, rx, ry, baseRot, spinDeg, lifeMax;
        private float delay, life = 0f;

        EllipseRing(float cx, float cy, float rx, float ry,
                    float baseRot, float spinDeg, float delay, float lifeMax) {
            super("signal_slash_ring.png");
            this.cx = cx;
            this.cy = cy;
            this.rx = rx;
            this.ry = ry;
            this.baseRot = baseRot;
            this.spinDeg = spinDeg;
            this.delay = delay;
            this.lifeMax = lifeMax;
            origin.set(width / 2f, height / 2f);
            x = cx - origin.x;
            y = cy - origin.y;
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
            // 展开：0.55 → 1.10（ease-out）
            float e = 1f - (1f - p) * (1f - p);
            float expand = 0.55f + 0.55f * e;
            scale.set(rx * expand / TEX_RING_RADIUS, ry * expand / TEX_RING_RADIUS);
            angle = baseRot + spinDeg * life;
            x = cx - origin.x;
            y = cy - origin.y;
            float a;
            if (life < 0.07f) {
                a = life / 0.07f;                 // 淡入
            } else if (p <= 0.60f) {
                a = 1f;
            } else {
                a = Math.max(0f, 1f - (p - 0.60f) / 0.40f);   // 最后 40% 淡出
            }
            alpha(a);
        }
    }
}
