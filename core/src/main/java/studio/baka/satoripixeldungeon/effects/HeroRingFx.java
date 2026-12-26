package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Luna's ring-weapon hit feedback: a crimson-white halo burst (swirl petals, shock ring and
 * cardinal spikes) with white/red sparks, spawned only when the spinning ring lands on an enemy.
 */
public class HeroRingFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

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
