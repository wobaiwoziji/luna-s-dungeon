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
 * 「达尔文」4 件套冲击波特效（用户 2026-12-28）。
 *
 * <p>触发：{@code DarwinSet.releaseShockwave()}（三色标记集齐）时调用 {@link #show()}。
 * 以自机为中心扩散两圈金白色光环（素材复用 signal_slash_ring.png 96×96，线性染金/白），
 * 外圈 0.62s 内从 0.25 倍扩散到 1.9 倍（约 182px ≈ 10 格直径，对应冲击波直径 10 格），
 * 内圈延迟 0.08s、1.5 倍；同时向四周喷出 18 颗白/金火花（spark_white.png，HeroTipSpark）。
 * 全部加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）。
 *
 * <p>怎么改：光圈大小/时间改 show() 里的 Ring 参数；颜色改 hardlight 的 rgb；特效时长看 DURATION。
 */
public class DarwinShockwaveFx {

    /** 整体特效时长（秒）。 */
    public static final float DURATION = 0.85f;

    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        float cx = c.x;
        float cy = c.y + 4f;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : s.parent;
        if (layer == null) return;

        // 外圈：金白色大环，扩散到约 10 格直径
        layer.add(new Ring(cx, cy, 0f, 0.62f, 0.25f, 1.9f, 0xFFE6A0, 0.35f));
        // 内圈：白色亮环，稍晚出现
        layer.add(new Ring(cx, cy, 0.08f, 0.55f, 0.15f, 1.5f, 0xFFFFFF, 0.40f));

        int count = 18;
        if (GameScene.weaponLayer == null) return;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.25f, 0.25f));
            float sp = Random.Float(60f, 130f);
            float vx = (float) Math.cos(ang) * sp;
            float vy = (float) Math.sin(ang) * sp * 0.75f;
            int col = Random.Float() < 0.5f ? 0xFFFFFF : 0xFFE6A0;
            layer.add(new HeroTipSpark(cx, cy, vx, vy, Random.Float(0.3f, 0.6f), col));
        }
    }

    /** 扩散 + 淡出光环。 */
    private static class Ring extends Image {
        private float delay;
        private final float dur, s0, s1, fadeStart;
        private final float baseX, baseY;
        private float life = 0f;

        Ring(float cx, float cy, float delay, float dur, float s0, float s1, int color, float fadeStart) {
            super("signal_slash_ring.png");
            if (color != 0xFFFFFF) hardlight(color);
            this.delay = delay;
            this.dur = dur;
            this.s0 = s0;
            this.s1 = s1;
            this.fadeStart = fadeStart;
            this.baseX = cx;
            this.baseY = cy;
            origin.set(width / 2f, height / 2f);
            x = cx - origin.x;
            y = cy - origin.y;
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
            float e = 1f - (1f - p) * (1f - p); // ease-out
            scale.set(s0 + (s1 - s0) * e);
            x = baseX - width * scale.x / 2f;
            y = baseY - height * scale.y / 2f;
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
}
