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
        Image im = new Image("impact_ring.png") {
            private static final float MAX_LIFE = 0.26f;
            private float life = 0f;

            {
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
                alpha(k < 0.5f ? 1f : (1f - k) / 0.5f);
            }
        };
        add(target, im);

        // swirling white & crimson sparks thrown tangentially around the burst
        int[] colors = {0xFFFFFF, 0xFFDCD4, 0xF03038, 0xC41620, 0x8E0C16};
        int count = 10;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.3f, 0.3f));
            float speed = Random.Float(30f, 80f);
            // mostly tangential (swirl) with a little outward push
            float vx = (float) (-Math.sin(ang) * speed + Math.cos(ang) * 18f);
            float vy = (float) (Math.cos(ang) * speed + Math.sin(ang) * 18f);
            float life = Random.Float(0.15f, 0.28f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, life, color));
        }
    }
}
