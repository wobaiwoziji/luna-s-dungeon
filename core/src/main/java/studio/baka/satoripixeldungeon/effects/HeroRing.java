package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

/**
 * Huntress weapon: a red/black spiked ring that spins at the target's tile during an attack.
 * ring_huntress.png is a strip of 16 pre-rotated 32x32 frames (one full turn).
 */
public class HeroRing extends Image {

    private static final int CELL = 32;
    private static final int FRAMES = 16;
    private static final float DURATION = 0.42f;

    private final float cx, cy;
    private float time;
    private int lastFrame = -1;

    public HeroRing(int cell) {
        super("ring_huntress.png");
        PointF c = DungeonTilemap.tileCenterToWorld(cell);
        cx = c.x;
        cy = c.y;
        origin.set(0f, 0f);
        frame(0, 0, CELL, CELL);
        scale.set(0.6f);
        x = cx - width * scale.x / 2f;
        y = cy - height * scale.y / 2f;
        time = 0f;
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
        int f = Math.min(FRAMES - 1, (int) (p * FRAMES));
        if (f != lastFrame) {
            lastFrame = f;
            frame(f * CELL, 0, CELL, CELL);
        }
        // quick pop-in: 0.6 -> 1.0, then settle to 0.9; keep centred on the target tile
        float s;
        if (p < 0.2f) {
            s = 0.6f + (p / 0.2f) * 0.4f;
        } else {
            s = 1.0f - ((p - 0.2f) / 0.8f) * 0.1f;
        }
        scale.set(s);
        x = cx - width * s / 2f;
        y = cy - height * s / 2f;
        alpha(p < 0.7f ? 1f : 1f - (p - 0.7f) / 0.3f);
    }

    public static void show(CharSprite target, int cell) {
        if (target == null || target.parent == null) return;
        HeroRing r = new HeroRing(cell);
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(r);
        } else {
            target.parent.addToFront(r);
        }
    }
}
