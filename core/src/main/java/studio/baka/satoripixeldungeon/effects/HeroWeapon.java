package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Weapon that only appears while the hero attacks. It is rotated around the
 * hand position to follow the swing of the attack animation, then removed.
 * The texture points to the right (hilt on the left at GRIP_X/GRIP_Y).
 * During the swing phase small white sparks are emitted at the blade tip to
 * trace the tip's path.
 */
public class HeroWeapon extends Image {

    private static final float DURATION = 0.33f;
    private static final float GRIP_X = 6.5f;
    private static final float GRIP_Y = 2.5f;
    private static final float TIP_LEN = 21.5f;   // blade tip distance from the grip

    private static final float SWING_START = 0.20f;
    private static final float SWING_END = 0.52f;
    private static final float SPARK_SPACING = 1.3f;   // px between sparks along the tip path

    private final CharSprite target;
    private final float dir;
    private float time;
    private float tipX, tipY;
    private float lastTipX, lastTipY;
    private boolean hasLastTip;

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
        // blade tip position (image rotates around the grip origin)
        float rad = (float) Math.toRadians(deg);
        tipX = handX + (float) Math.cos(rad) * TIP_LEN;
        tipY = handY + (float) Math.sin(rad) * TIP_LEN;
    }

    private void emitAlong(float x0, float y0, float x1, float y1) {
        if (parent == null) return;
        float dx = x1 - x0, dy = y1 - y0;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        int n = Math.max(1, Math.round(dist / SPARK_SPACING));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            float px = x0 + dx * t + Random.Float(-0.6f, 0.6f);
            float py = y0 + dy * t + Random.Float(-0.6f, 0.6f);
            float vx = Random.Float(-5f, 5f);
            float vy = Random.Float(-5f, 5f);
            float life = Random.Float(0.22f, 0.32f);
            parent.add(new HeroTipSpark(px, py, vx, vy, life));
        }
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
        if (p >= SWING_START && p <= SWING_END) {
            if (!hasLastTip) {
                hasLastTip = true;
                lastTipX = tipX;
                lastTipY = tipY;
                emitAlong(tipX, tipY, tipX, tipY);
            } else {
                emitAlong(lastTipX, lastTipY, tipX, tipY);
                lastTipX = tipX;
                lastTipY = tipY;
            }
        } else if (p < SWING_START) {
            hasLastTip = false;
        }
    }

    public static void show(CharSprite target, String texture) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture);
        target.parent.addToFront(w);
    }
}
