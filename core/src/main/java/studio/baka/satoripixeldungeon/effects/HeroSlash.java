package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Thin white crescent slash emitted from the sword tip during the swing.
 * The crescent orbits the grip point with the same angle curve as HeroWeapon,
 * so it appears at the top and sweeps down to the bottom following the blade.
 * Texture: slash_white.png (28x28; arc centre at ARC_CX/ARC_CY, arc opens left).
 */
public class HeroSlash extends Image {

    // must match HeroWeapon's timing so the crescent tracks the blade
    private static final float TOTAL = 0.33f;
    private static final float SWING_START = 0.20f;
    private static final float SWING_END = 0.52f;
    private static final float FADE_END = 0.68f;

    private static final float ARC_CX = 7.5f;
    private static final float ARC_CY = 14f;

    private final CharSprite target;
    private final float dir;
    private float time;

    public HeroSlash(CharSprite target) {
        super("slash_white.png");
        this.target = target;
        dir = target.flipHorizontal ? -1f : 1f;
        origin.set(ARC_CX, ARC_CY);
        alpha(0f);
        time = 0f;
        follow(0f);
    }

    private void follow(float p) {
        if (target == null) return;
        PointF c = target.center();
        float handX = c.x + dir * 5f;
        float handY = c.y + 5.5f;
        x = handX - ARC_CX;
        y = handY - ARC_CY;
        float deg;
        if (p < SWING_START) {
            deg = -110f - (p / SWING_START) * 20f;
        } else if (p < SWING_END) {
            deg = -130f + ((p - SWING_START) / (SWING_END - SWING_START)) * 180f;
        } else {
            deg = 50f + Math.min(1f, (p - SWING_END) / (SWING_END - SWING_START)) * 20f;
        }
        if (dir < 0) deg = 180f - deg;
        angle = deg;
    }

    @Override
    public void update() {
        super.update();
        if (parent == null) return;
        time += Game.elapsed;
        float p = time / TOTAL;
        if (p >= FADE_END) {
            killAndErase();
            return;
        }
        follow(p);
        if (p < SWING_START) {
            alpha(0f);
        } else if (p < SWING_END) {
            alpha(1f);
        } else {
            alpha(1f - (p - SWING_END) / (FADE_END - SWING_END));
        }
    }

    public static void show(CharSprite target) {
        if (target == null || target.parent == null) return;
        HeroSlash s = new HeroSlash(target);
        target.parent.addToFront(s);
    }
}
