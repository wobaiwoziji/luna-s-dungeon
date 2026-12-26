package studio.baka.satoripixeldungeon.effects;

import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Visual effects for the rogue's spear thrust:
 *  - icy-blue afterimage ghosts of the spear left behind during the lunge
 *  - a fast cyan speed line flashing along the thrust direction
 *  - a star-shaped impact flash at the target tile
 * All effects are added to GameScene.weaponLayer so they render above walls like the spear itself.
 */
public class HeroThrustFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

    /** Afterimage copy of the spear at its current pose, shifted slightly behind the real weapon. */
    public static void ghost(final CharSprite target, final HeroWeapon src, final float offX, final float offY) {
        Image g = new Image(src.texture) {
            private static final float MAX_LIFE = 0.16f;
            private float life = 0f;

            {
                flipHorizontal = src.flipHorizontal;
                flipVertical = src.flipVertical;
                frame(frame());
                scale.set(src.scale);
                origin.set(src.origin);
                angle = src.angle;
                x = src.x + offX;
                y = src.y + offY;
                tint(0x9EDCFF, 0.72f);   // icy-blue silhouette
                alpha(0.62f);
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
                alpha(0.62f * (1f - k) * (1f - k));
            }
        };
        add(target, g);
    }

    /** Fast cyan speed line starting near the spear tip and shooting forward along the thrust direction. */
    public static void streak(final CharSprite target, final float anchorX, final float anchorY, final float screenDeg) {
        Image s = new Image("thrust_streak.png") {
            private static final float MAX_LIFE = 0.17f;
            private float life = 0f;
            private final float rad = (float) Math.toRadians(screenDeg);

            {
                origin.set(0f, height / 2f);
                angle = screenDeg;
                x = anchorX;
                y = anchorY - height / 2f;
                scale.set(0.5f, 1f);
                alpha(0.95f);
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
                // shoot forward and stretch out while fading
                float speed = 70f * (1f - 0.5f * k);
                x += (float) Math.cos(rad) * speed * Game.elapsed;
                y += (float) Math.sin(rad) * speed * Game.elapsed;
                scale.set(0.5f + 0.55f * k, 1f + 0.35f * Math.min(1f, k * 3f));
                alpha(0.95f * (1f - k) * (1f - k));
            }

            @Override
            public void draw() {
                Blending.setLightMode();
                super.draw();
                Blending.setNormalMode();
            }
        };
        add(target, s);
    }

    /** Cyan-white star flash centred on the target tile. */
    public static void impact(final CharSprite target, final float cx, final float cy) {
        Image im = new Image("thrust_impact.png") {
            private static final float MAX_LIFE = 0.24f;
            private float life = 0f;

            {
                origin.set(width / 2f, height / 2f);
                x = cx - origin.x;
                y = cy - origin.y;
                scale.set(0.5f);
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
                float pop = 1f - (1f - k) * (1f - k);
                float s = 0.5f + 0.75f * pop;
                scale.set(s, s);
                angle = 18f * pop;
                alpha((1f - k) * (1f - k));
            }

            @Override
            public void draw() {
                Blending.setLightMode();
                super.draw();
                Blending.setNormalMode();
            }
        };
        add(target, im);
    }
}
