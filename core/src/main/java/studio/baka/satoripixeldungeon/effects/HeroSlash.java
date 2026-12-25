package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Red crescent slash shown in front of the hero when attacking.
 * Texture: slash.png = 3 frames of 28x28 (thin arc -> bright crescent -> fading arc).
 */
public class HeroSlash extends Image {

    private static final int FRAME_W = 28;
    private static final int FRAME_H = 28;
    private static final float DURATION = 0.27f;

    private final CharSprite target;
    private final float dir;
    private float time;

    public HeroSlash(CharSprite target) {
        super("slash.png");
        this.target = target;
        dir = target.flipHorizontal ? -1f : 1f;
        flipHorizontal = target.flipHorizontal;
        frame(0, 0, FRAME_W, FRAME_H);
        alpha(0.95f);
        follow(0f);
    }

    private void follow(float advance) {
        if (target == null) return;
        PointF c = target.center();
        x = c.x + dir * (target.width() * 0.5f + 10f) - FRAME_W / 2f + dir * advance;
        y = c.y - FRAME_H / 2f - 2f;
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
        int f = p < 0.30f ? 0 : (p < 0.65f ? 1 : 2);
        frame(f * FRAME_W, 0, FRAME_W, FRAME_H);
        follow(p * 5f);
        alpha(p < 0.55f ? 0.95f : 0.95f * (1f - (p - 0.55f) / 0.45f));
    }

    public static void show(CharSprite target) {
        if (target == null || target.parent == null) return;
        HeroSlash s = new HeroSlash(target);
        target.parent.addToFront(s);
    }
}
