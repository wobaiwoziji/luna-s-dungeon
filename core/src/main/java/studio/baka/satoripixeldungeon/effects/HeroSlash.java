package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Thin white crescent that traces the sword tip's swing path.
 * slash_white.png holds 4 frames of 48x48: the arc grows from a short segment
 * at the start of the sweep (-130 deg, top) until the full crescent is drawn
 * at the end of the swing (+50 deg, bottom). Pivot = grip point.
 */
public class HeroSlash extends Image {

    private static final float TOTAL = 0.33f;        // same as HeroWeapon
    private static final float SWING_START = 0.20f;  // windup ends / swing starts
    private static final float SWING_END = 0.52f;    // swing ends
    private static final float FADE_END = 0.70f;

    private static final int FRAME = 48;
    private static final float CENTER = 24f;
    private static final int FRAMES = 4;

    private final CharSprite target;
    private final float dir;
    private float time;
    private int lastFrame = -1;

    public HeroSlash(CharSprite target) {
        super("slash_white.png");
        this.target = target;
        dir = target.flipHorizontal ? -1f : 1f;
        flipHorizontal = dir < 0;
        alpha(0f);
        time = 0f;
        frame(0, 0, FRAME, FRAME);
        lastFrame = 0;
        follow();
    }

    private void follow() {
        if (target == null) return;
        PointF c = target.center();
        float handX = c.x + dir * 5f;
        float handY = c.y + 5.5f;
        x = handX - CENTER;
        y = handY - CENTER;
    }

    private void setFrame(int f) {
        if (f != lastFrame) {
            frame(f * FRAME, 0, FRAME, FRAME);
            lastFrame = f;
        }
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
        follow();
        if (p < SWING_START) {
            alpha(0f);
            return;
        }
        if (p < SWING_END) {
            float q = (p - SWING_START) / (SWING_END - SWING_START);
            setFrame(Math.min(FRAMES - 1, (int) (q * FRAMES)));
            alpha(1f);
        } else {
            setFrame(FRAMES - 1);
            alpha(1f - (p - SWING_END) / (FADE_END - SWING_END));
        }
    }

    public static void show(CharSprite target) {
        if (target == null || target.parent == null) return;
        HeroSlash s = new HeroSlash(target);
        target.parent.addToFront(s);
    }
}
