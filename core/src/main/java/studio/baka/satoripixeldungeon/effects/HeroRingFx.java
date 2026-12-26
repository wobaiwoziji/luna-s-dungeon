package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 露娜（HUNTRESS）环刃的命中反馈：红白“向内切割”螺旋（4 帧由外向内收缩，最后汇聚成中心闪光）
 * + 10 颗向中心螺旋吸入的火花。
 *
 * <p>贴图 impact_ring.png：4 帧 × 31×31 横向图集（124×31），脚本 make_ring_hit.py。
 * 只在环刃命中判定成功后由 {@code HeroSprite.onAttackHit}（HUNTRESS 分支）调用，
 * 环刃旋转动画本身在 {@link HeroRing}，两者分开，闪避时只转环不触发本特效。
 * 改效果：改贴图脚本重生成 impact_ring.png；改节奏改 MAX_LIFE / FRAMES；改粒子改 colors 与 speed。
 */
public class HeroRingFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

    /** 在 (cx, cy) 处播放向内切割爆发；cx/cy 用格子中心 y-6（与环刃中心一致）。 */
    public static void impact(final CharSprite target, final float cx, final float cy) {
        // 4 pre-rendered 31x31 frames: crimson-white spiral cuts shrinking inward toward a centre flash
        Image im = new Image("impact_ring.png") {
            private static final int FRAME = 31;
            private static final int FRAMES = 4;
            private static final float MAX_LIFE = 0.26f;
            private float life = 0f;
            private int lastFrame = -1;

            {
                frame(0, 0, FRAME, FRAME);
                origin.set(width / 2f, height / 2f);
                x = cx - origin.x;
                y = cy - origin.y;
                alpha(1f);
            }

            @Override
            public void update() {
                super.update();
                life += Game.elapsed;
                if (life >= MAX_LIFE) {
                    killAndErase();
                    return;
                }
                float k = life / MAX_LIFE;
                int f = Math.min(FRAMES - 1, (int) (k * FRAMES));
                if (f != lastFrame) {
                    lastFrame = f;
                    frame(f * FRAME, 0, FRAME, FRAME);
                }
                alpha(k < 0.72f ? 1f : (1f - k) / 0.28f);
            }
        };
        add(target, im);

        // white & crimson sparks pulled inward (spiralling toward the centre)
        int[] colors = {0xFFFFFF, 0xFFDCD4, 0xF03038, 0xC41620, 0x8E0C16};
        int count = 10;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.3f, 0.3f));
            float r = Random.Float(8f, 13f);
            float sx = cx + (float) Math.cos(ang) * r;
            float sy = cy + (float) Math.sin(ang) * r;
            float sp = Random.Float(38f, 78f);      // inward speed
            float tan = Random.Float(16f, 34f);     // spiral curve
            float vx = (float) (-Math.cos(ang) * sp - Math.sin(ang) * tan);
            float vy = (float) (-Math.sin(ang) * sp + Math.cos(ang) * tan);
            float life = Random.Float(0.14f, 0.24f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(sx, sy, vx, vy, life, color));
        }
    }
}
