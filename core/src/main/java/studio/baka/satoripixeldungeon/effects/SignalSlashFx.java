package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 黄色信号球点击特效（参考用户录屏 屏幕录制 2026-12-27 114121.mp4 的剑气）：
 * 点击黄球时以自机为中心释放一圈白色剑气斩击 —— 扩散白环、上下两道大月牙剑气 + 一道斜月牙、
 * 自机前方的白色星爆、多条残留的细弧剑光，以及一圈白色/冰白火花粒子，约 1.1 秒后全部消失。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 里点击的球是黄色（散球/二连组/三连组都触发）时
 * 调用 {@link #show()}。与红色/蓝色球的点击反馈互相独立（红球目前没有世界特效）。
 *
 * <p>素材（脚本 D:\temp\luna-art\make_yellow_slash_fx.py，全部在 android/src/main/assets/）：
 * <ul>
 *   <li>{@code signal_slash_ring.png} 96×96 细白环：0.55s 内 scale 0.25→1.25 扩散，后段淡出；</li>
 *   <li>{@code signal_slash_wave.png} 96×40 白色月牙剑气：主月牙 0.55→1.55 倍 0.42s 向自机面向方向扫出，
 *       反向第二道延迟 0.10s（旋转 180°），第三道斜月牙延迟 0.18s；</li>
 *   <li>{@code signal_slash_star.png} 32×32 白色四芒星爆：延迟 0.20s 出现在自机前方（facing 方向 22px），
 *       0.45→1.55 倍 0.50s，缓慢旋转；</li>
 *   <li>{@code signal_slash_streak.png} 64×10 细弧剑光：4 条不同角度（-32/8/52/128°）延迟 0.10~0.34s 出现，
 *       沿角度方向缓慢外移，0.85s 内淡出；</li>
 *   <li>粒子：26 颗 "spark_white.png" 白色/冰白火花（特效只用白色，不要用黄色），
 *       0~0.45s 随机延迟出现，从中心向外喷（略向 facing 方向偏移）。</li>
 * </ul>
 *
 * <p>图层：全部加到 {@code GameScene.weaponLayer}（角色与墙之上，世界坐标）；没有时退回角色父组。
 * 改法：时长改各 TimedFx 构造参数与 {@link #DURATION}；形状改素材脚本；数量/颜色看 show() 里的循环；
 * 想让月牙更大/更久改 TimedFx 的 s0/s1/dur/fadeStart。
 */
public class SignalSlashFx {

    /** 整体特效参考时长（秒）；最后一个残留剑光约 0.34+0.85=1.19s 结束。 */
    public static final float DURATION = 1.15f;

    /** 点击黄色信号球时调用：以自机为中心释放白色剑气特效。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        float cx = c.x;
        float cy = c.y;
        boolean left = s.facingLeft();
        float dir = left ? -1f : 1f;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : s.parent;
        if (layer == null) return;

        // 1) 地面扩散白环（环形冲击波）
        layer.add(new TimedFx("signal_slash_ring.png", cx, cy + 4f,
                0f, 0.55f, 0.25f, 1.25f, 0f, 0.35f));
        // 2) 主月牙剑气：向自机面向方向横向扫出
        TimedFx main = new TimedFx("signal_slash_wave.png", cx, cy - 2f,
                0f, 0.42f, 0.55f, 1.55f, 0f, 0.62f);
        main.vx = dir * 10f;
        layer.add(main);
        // 3) 反向第二道月牙：稍晚出现，旋转 180°，上下对称
        TimedFx back = new TimedFx("signal_slash_wave.png", cx, cy + 2f,
                0.10f, 0.42f, 0.45f, 1.35f, 180f, 0.62f);
        back.vx = -dir * 8f;
        layer.add(back);
        // 4) 第三道斜月牙
        TimedFx diag = new TimedFx("signal_slash_wave.png", cx, cy,
                0.18f, 0.40f, 0.35f, 1.15f, left ? -28f : 28f, 0.60f);
        diag.vx = dir * 12f;
        layer.add(diag);
        // 5) 自机前方的白色星爆（命中点）
        TimedFx star = new TimedFx("signal_slash_star.png", cx + dir * 22f, cy - 3f,
                0.20f, 0.50f, 0.45f, 1.55f, 0f, 0.35f);
        star.spin = -40f;
        layer.add(star);
        // 6) 残留的细弧剑光：不同角度出现，缓慢外移并淡出
        float[] angles = {-32f, 8f, 52f, 128f};
        float[] delays = {0.10f, 0.18f, 0.26f, 0.34f};
        for (int i = 0; i < angles.length; i++) {
            float rad = (float) Math.toRadians(angles[i]);
            TimedFx st = new TimedFx("signal_slash_streak.png",
                    cx + Random.Float(-6f, 6f), cy + Random.Float(-5f, 5f),
                    delays[i], 0.85f, 0.7f, 1.35f, angles[i], 0.15f);
            st.vx = (float) Math.cos(rad) * 14f * dir;
            st.vy = (float) Math.sin(rad) * 14f;
            layer.add(st);
        }
        // 7) 火花粒子：白/冰白，0~0.45s 延迟出现，从中心向外喷
        int count = 26;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.3f, 0.3f));
            float sp = Random.Float(24f, 70f);
            float delay = Random.Float(0f, 0.45f);
            float vx = (float) Math.cos(ang) * sp + dir * 10f;
            float vy = (float) Math.sin(ang) * sp * 0.75f - 6f;
            // 用户要求特效只用白色：白 / 冰白两种白色系
            int col = Random.Float() < 0.7f ? 0xFFFFFF : 0xE6EEFF;
            layer.add(new Spark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, Random.Float(0.25f, 0.55f), delay, col));
        }
    }

    /** 通用延迟定时特效：delay 后出现，按 ease-out 从 s0 放大到 s1，按 fadeStart 后段淡出，life 结束自毁。 */
    private static class TimedFx extends Image {
        private float delay;
        private final float dur, s0, s1, rotDeg, fadeStart;
        private final float baseX, baseY;
        private float life = 0f;
        float vx = 0f, vy = 0f;   // 中心漂移速度（px/s）
        float spin = 0f;          // 旋转速度（deg/s）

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
            float e = 1f - (1f - p) * (1f - p);       // ease-out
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
