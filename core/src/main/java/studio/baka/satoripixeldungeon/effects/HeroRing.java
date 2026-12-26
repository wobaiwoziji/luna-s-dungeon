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
 * The ring is split into two halves so the enemy appears to sit inside it:
 *   - upper half is drawn behind the mobs (under the enemy)
 *   - lower half (this Image) is drawn on weaponLayer above the enemy
 */
public class HeroRing extends Image {

    private static final int CELL = 32;
    private static final int HALF = 16;
    private static final int FRAMES = 16;
    private static final float DURATION = 0.42f;

    private final Image backHalf;
    private final float cx, cy;
    private final boolean hitEnemy;
    private final CharSprite owner;
    private boolean impactSpawned;
    private float time;
    private int lastFrame = -1;

    public HeroRing(int cell, boolean hitEnemy, CharSprite owner) {
        super("ring_huntress.png");
        PointF c = DungeonTilemap.tileCenterToWorld(cell);
        cx = c.x;
        cy = c.y - 6f; // raise the ring a few pixels so it wraps the enemy's body, not its feet
        this.hitEnemy = hitEnemy;
        this.owner = owner;
        origin.set(0f, 0f);
        // this image = lower half (rows 16..31 of each 32x32 frame)
        frame(0, HALF, CELL, HALF);
        backHalf = new Image("ring_huntress.png");
        backHalf.origin.set(0f, 0f);
        // upper half (rows 0..15)
        backHalf.frame(0, 0, CELL, HALF);
        time = 0f;
    }

    @Override
    public void update() {
        super.update();
        if (parent == null) return;
        time += Game.elapsed;
        if (time >= DURATION) {
            backHalf.killAndErase();
            killAndErase();
            return;
        }
        float p = time / DURATION;
        // hit feedback for Luna: crimson-white halo burst on the enemy as the ring completes its spin
        if (hitEnemy && !impactSpawned && p >= 0.5f) {
            impactSpawned = true;
            HeroRingFx.impact(owner, cx, cy);
        }
        int f = Math.min(FRAMES - 1, (int) (p * FRAMES));
        if (f != lastFrame) {
            lastFrame = f;
            frame(f * CELL, HALF, CELL, HALF);
            backHalf.frame(f * CELL, 0, CELL, HALF);
        }
        // quick pop-in: 0.6 -> 1.0, then settle to 0.9
        float s;
        if (p < 0.2f) {
            s = 0.6f + (p / 0.2f) * 0.4f;
        } else {
            s = 1.0f - ((p - 0.2f) / 0.8f) * 0.1f;
        }
        float x = cx - (CELL * s) / 2f;
        float top = cy - (CELL * s) / 2f;
        scale.set(s);
        alpha(p < 0.7f ? 1f : 1f - (p - 0.7f) / 0.3f);
        this.x = x;
        this.y = top + HALF * s;

        backHalf.scale.set(s);
        backHalf.alpha(alpha());
        backHalf.x = x;
        backHalf.y = top;
    }

    public static void show(CharSprite target, int cell, boolean hitEnemy) {
        if (target == null || target.parent == null) return;
        HeroRing r = new HeroRing(cell, hitEnemy, target);
        // upper half behind all mobs (and therefore behind the enemy)
        // upper half goes to the floor-level layer so it stays behind enemies (hero lives above mobs now)
        if (GameScene.shadowLayer != null) {
            GameScene.shadowLayer.add(r.backHalf);
        } else {
            target.parent.addToBack(r.backHalf);
        }
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(r);
        } else {
            target.parent.addToFront(r);
        }
    }
}
