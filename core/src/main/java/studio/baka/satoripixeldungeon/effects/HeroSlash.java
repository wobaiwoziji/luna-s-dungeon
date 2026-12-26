package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * Thin white crescent slash shown in front of the warrior during the sword swing.
 * Texture: slash_white.png (28x28, thin arc opening toward the hero).
 */
public class HeroSlash extends Image {

    private static final float DELAY = 0.045f;
    private static final float DURATION = 0.20f;

    private final CharSprite target;
    private final float dir;
    private float time;

    public HeroSlash(CharSprite target) {
        super("slash_white.png");
        this.target = target;
        dir = target.flipHorizontal ? -1f : 1f;
        flipHorizontal = dir < 0;
        alpha(0f);
        time = 0f;
        follow(0f);
    }

    private void follow(float p) {
        if (target == null) return;
        PointF c = target.center();
        x = c.x + dir * (3f + p * 4f) - width / 2f;
        y = c.y + 2f - height / 2f;
    }

    @Override
    public void update() {
        super.update();
        if (parent == null) return;
        time += Game.elapsed;
        float t = time - DELAY;
        if (t >= DURATION) {
            killAndErase();
            return;
        }
        if (t < 0) {
            alpha(0f);
            return;
        }
        float p = t / DURATION;
        follow(p);
        alpha(p < 0.45f ? 1f : 1f - (p - 0.45f) / 0.55f);
    }

    public static void show(CharSprite target) {
        if (target == null || target.parent == null) return;
        HeroSlash s = new HeroSlash(target);
        target.parent.addToFront(s);
    }
}
