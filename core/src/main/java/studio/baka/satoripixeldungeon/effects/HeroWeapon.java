package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Weapon that only appears while the hero attacks. It is rotated around the
 * hand position to follow the swing of the attack animation, then removed.
 * The texture points to the right (hilt on the left at GRIP_X/GRIP_Y).
 */
public class HeroWeapon extends Image {

    private static final float DURATION = 0.33f;
    private static final float GRIP_X = 6.5f;
    private static final float GRIP_Y = 2.5f;

    private final CharSprite target;
    private final float dir;
    private float time;

    public HeroWeapon(CharSprite target, String texture) {
        super(texture);
        this.target = target;
        dir = target.flipHorizontal ? -1f : 1f;
        origin.set(GRIP_X, GRIP_Y);
        time = 0f;
        updatePose(0f);
    }

    private void updatePose(float p) {
        if (target == null) return;
        PointF c = target.center();
        float handX = c.x + dir * 5f;
        float handY = c.y + 5.5f;
        x = handX - origin.x;
        y = handY - origin.y;
        // screen degrees: 0 = right, negative = up, positive = down
        float deg;
        if (p < 0.20f) {
            deg = -110f - (p / 0.20f) * 20f;                       // windup: raise back to -130
        } else if (p < 0.52f) {
            deg = -130f + ((p - 0.20f) / 0.32f) * 180f;            // swing: -130 -> +50
        } else {
            deg = 50f + ((p - 0.52f) / 0.48f) * 25f;               // settle: 50 -> 75
        }
        if (dir < 0) {
            deg = 180f - deg;                                      // mirror for left-facing
        }
        angle = deg;
    }

    @Override
    public void update() {
        super.update();
        if (parent == null) return;
        time += Game.elapsed;
        if (time >= DURATION) {
            killAndErase();
            return;
        }
        float p = time / DURATION;
        updatePose(p);
        alpha(p < 0.85f ? 1f : 1f - (p - 0.85f) / 0.15f);
    }

    public static void show(CharSprite target, String texture) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture);
        target.parent.addToFront(w);
    }
}
