package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 黄色信号球点击特效（用户 2026-12-28 重做：像旋转的椭圆鸟巢一样的白色刀光）。
 *
 * <p>旧版（扩散环 + 多道月牙 + 星爆 + 细弧 + 26 颗火花）太乱，已整体替换为：
 * <ul>
 *   <li>一个以自机为中心的<b>椭圆形刀刃圈</b>（横向椭圆 rx≈26px、ry≈12.5px，另加 2 条内圈 rx≈20px、ry≈9.5px），
 *       由约 10 片白色月牙刀光 {@code signal_slash_wave.png}（96×40，纯白/冰白）沿椭圆轨道排列，像鸟巢的枝条一样
 *       交替朝外/朝内、彼此交叠成“巢”；</li>
 *   <li><b>整体绕自机旋转</b>：每片月牙沿椭圆轨道以 ~300°/s 公转（{@link #ANGULAR_SPEED}），
 *       同时自身方向保持“径向朝外/朝内”（凸面交替朝外/朝内），读作旋转的椭圆形鸟巢刀光；</li>
 *   <li>节奏：0~0.05s 错峰出现，0.12s 内从 0.22 放大到 0.50 倍，整体 {@link #DURATION}=0.85s，
 *       最后 35% 时间淡出后自动销毁；只用白色/冰白色，不加任何黄色或别的杂物特效。</li>
 * </ul>
 * 加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）；没有时退回角色父组。
 * 改法：椭圆大小改 {@link #RX}/{@link #RY}；转速改 {@link #ANGULAR_SPEED}；弧片数改 {@link #ARC_COUNT}；
 * 时长改 {@link #DURATION}；形状/颜色改素材 D:\temp\luna-art\make_yellow_slash_fx.py 的 signal_slash_wave.png。
 * 预览脚本 D:\temp\luna-art\make_yellow_nest_preview.py。
 */
public class SignalSlashFx {

    /** 整体特效时长（秒）：全部月牙按 0~0.05s 延迟出现，整体约 0.85s 后结束。 */
    public static final float DURATION = 0.85f;
    /** 主圈椭圆半径（px，横向椭圆：宽 > 高）。 */
    public static final float RX = 26f;
    public static final float RY = 12.5f;
    /** 公转角速度（度/秒）：整体像鸟巢一样绕自机旋转。 */
    public static final float ANGULAR_SPEED = 300f;
    /** 刀光弧片数量（外圈+内圈共 10 片）。 */
    public static final int ARC_COUNT = 10;

    /** 点击黄色信号球时调用：以自机为中心播放旋转的椭圆形鸟巢刀光。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : s.parent;
        if (layer == null) return;

        for (int i = 0; i < ARC_COUNT; i++) {
            // 前 8 片在主椭圆（rx=26, ry=12.5），后 2 片在略小的内圈（rx=20, ry=9.5）叠出“鸟巢”的层次
            boolean inner = i >= 8;
            float rx = inner ? RX * 0.78f : RX + (i % 2 == 0 ? 1.5f : -1.2f);
            float ry = inner ? RY * 0.76f : RY + (i % 3 == 0 ? 0.8f : -0.6f);
            float startAng = (float) (Math.PI * 2 * i / ARC_COUNT);
            float speed = ANGULAR_SPEED + (i % 3) * 14f;     // 略微不同步的转速让弧片错开，更像巢
            float delay = 0.012f * (i % 4);
            // 凸面交替朝外 / 朝内（鸟巢枝条交错）
            boolean outward = (i % 2 == 0);
            layer.add(new OrbitArc(c.x, c.y + 1f, rx, ry, startAng, speed, delay, outward));
        }
    }

    /**
     * 一片沿椭圆轨道公转的白色月牙刀光：位置 = 中心 + (cosθ*rx, sinθ*ry)，
     * θ = startAng + ω*t；朝向让月牙凸面交替朝外/朝内（径向），缩放 0.22→0.50，末尾 35% 淡出。
     */
    private static class OrbitArc extends Image {
        private final float cx, cy, rx, ry, startAng, omega; // omega: rad/s
        private final boolean outward;
        private float delay, life = 0f;

        OrbitArc(float cx, float cy, float rx, float ry,
                 float startAng, float speedDeg, float delay, boolean outward) {
            super("signal_slash_wave.png");
            this.cx = cx;
            this.cy = cy;
            this.rx = rx;
            this.ry = ry;
            this.startAng = startAng;
            this.omega = (float) Math.toRadians(speedDeg);
            this.delay = delay;
            this.outward = outward;
            origin.set(width / 2f, height / 2f);
            scale.set(0.22f);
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
            if (life >= DURATION) {
                killAndErase();
                return;
            }
            float p = life / DURATION;
            float ang = startAng + omega * life;
            // 椭圆轨道位置
            float px = cx + (float) Math.cos(ang) * rx;
            float py = cy + (float) Math.sin(ang) * ry;
            x = px - origin.x;
            y = py - origin.y;
            // 月牙纹理凸面朝上 (0,-1)：顺时针旋转 90°+θ 让凸面指向径向朝外；朝内则再 +180°
            float rot = 90f + (float) Math.toDegrees(ang);
            if (!outward) rot += 180f;
            angle = rot;
            // 出现时快速放大，保持到结束
            float grow = Math.min(1f, life / 0.12f);
            scale.set(0.22f + 0.28f * grow);
            // 开头 0.06s 淡入，最后 35% 淡出
            float a;
            if (life < 0.06f) {
                a = life / 0.06f;
            } else if (p <= 0.65f) {
                a = 1f;
            } else {
                a = Math.max(0f, 1f - (p - 0.65f) / 0.35f);
            }
            alpha(a);
        }
    }
}
