package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/**
 * Small white spark spawned at the sword tip during the swing; it drifts a little,
 * shrinks and fades out. Consecutive sparks leave a trail of the tip's path.
 */
public class HeroTipSpark extends Image {

    private final PointF vel;
    private final float maxLife;
    private float life;

    public HeroTipSpark(float x, float y, float vx, float vy, float maxLife) {
        this(x, y, vx, vy, maxLife, 0xFFFFFF);
    }

    public HeroTipSpark(float x, float y, float vx, float vy, float maxLife, int color) {
        super("spark_white.png");
        if (color != 0xFFFFFF) {
            hardlight(color);   // colour the white spark texture (used by the icy-blue spear thrust)
        }
        origin.set(width / 2f, height / 2f);
        this.x = x - width / 2f;
        this.y = y - height / 2f;
        vel = new PointF(vx, vy);
        this.maxLife = maxLife;
        life = 0f;
    }

    @Override
    public void update() {
        super.update();
        life += Game.elapsed;
        if (life >= maxLife) {
            killAndErase();
            return;
        }
        float p = life / maxLife;
        x += vel.x * Game.elapsed;
        y += vel.y * Game.elapsed;
        alpha(1f - p * p);
        scale.set(1f - 0.55f * p, 1f - 0.55f * p);
    }
}
