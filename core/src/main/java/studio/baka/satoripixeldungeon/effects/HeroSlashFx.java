package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Hit feedback for Alpha's sword slash (only spawned when the attack actually hits an enemy):
 * a crisp white/pink X-shaped slash cut with crimson edges and small red/white sparks.
 */
public class HeroSlashFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

    public static void impact(final CharSprite target, final float cx, final float cy, float screenDeg) {
        // small flat crescent slash strip: 8 pre-rotated 24x24 frames (0 = right, clockwise every 45 degrees)
        int idx = (Math.round(screenDeg / 45f) % 8 + 8) % 8;
        final int frameIdx = idx;
        // crisp pixel crescent slash: held opaque briefly, then quick fade (no runtime rotation / scaling)
        Image im = new Image("slash_hit.png") {
            private static final float MAX_LIFE = 0.22f;
            private float life = 0f;

            {
                frame(frameIdx * 24, 0, 24, 24);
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

        // fewer, smaller white-hot and blood-red sparks flicked out from the cut
        int[] colors = {0xFFFFFF, 0xFFE4DC, 0xF03030, 0xD01820, 0x9A0C16};
        int count = 7;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.4f, 0.4f));
            float speed = Random.Float(24f, 68f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.14f, 0.24f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-3f, 3f), cy + Random.Float(-3f, 3f),
                    vx, vy, life, color));
        }
    }

    /**
     * Roland's gun-blade melee hit: blunt impact feedback (shockwave ring, thick square-ended
     * impact cross, debris/dust chunks) - deliberately different from Alpha's cutting slash.
     */
    public static void impactBlunt(final CharSprite target, final float cx, final float cy) {
        // crisp pixel shock impact: held opaque briefly, then quick fade (1:1 scale, no rotation)
        Image im = new Image("impact_blunt.png") {
            private static final float MAX_LIFE = 0.24f;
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

        // slow heavy thud particles: grey/silver dust & debris chunks flying outward
        int[] colors = {0xFFFFFF, 0xDCE4EE, 0xB0BECA, 0x7E8A9A, 0x565E6E};
        int count = 9;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.3f, 0.3f));
            float speed = Random.Float(18f, 52f);   // slower than blade sparks -> heavy blunt feel
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.18f, 0.32f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, life, color));
        }
    }

    /**
     * Alpha's slash hit: crossed silver-white double cut (X) with a crimson core, 8 pre-rendered
     * direction frames, plus silver and red sparks.
     */
    public static void impactCross(final CharSprite target, final float cx, final float cy, float screenDeg) {
        int idx = (Math.round(screenDeg / 45f) % 8 + 8) % 8;
        final int frameIdx = idx;
        Image im = new Image("slash_hit_mage.png") {
            private static final float MAX_LIFE = 0.22f;
            private float life = 0f;

            {
                frame(frameIdx * 24, 0, 24, 24);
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

        // silver-white and crimson sparks flung from the crossing point
        int[] colors = {0xFFFFFF, 0xE6F2FC, 0xC4DAEC, 0xF03038, 0xE0262C, 0xC4141C, 0x9A0C16};
        int count = 8;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float speed = Random.Float(28f, 78f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.14f, 0.26f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-3f, 3f), cy + Random.Float(-3f, 3f),
                    vx, vy, life, color));
        }
        // extra crimson blood droplets flung off the cut with a little downward pull
        int[] blood = {0xF03038, 0xE0262C, 0xC4141C, 0x9A0C16, 0x7E0A12};
        for (int i = 0; i < 5; i++) {
            float ang = (float) (Math.PI * 2 * i / 5 + Random.Float(-0.5f, 0.5f));
            float speed = Random.Float(34f, 82f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed + 14f;
            float life = Random.Float(0.18f, 0.30f);
            add(target, new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, life, blood[Random.Int(blood.length)]));
        }
    }
}
