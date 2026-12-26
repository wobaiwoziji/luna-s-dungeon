package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

/**
 * 露娜（HUNTRESS）的武器攻击动画：红黑环刃在目标格旋转，而不是握在手中。
 *
 * <p>素材 ring_huntress.png：16 帧预旋转 32×32 横条（一整圈），由 {@code HeroSprite.showWeapon} 在
 * 每次近战攻击时调用 {@link #show} 播放，只负责“攻击动作”（命中/闪避都播放）。
 * 命中反馈（向内切割螺旋）不在这里，见 {@code HeroSprite.onAttackHit} -> {@link HeroRingFx#impact}。
 *
 * <p>分两半绘制以让敌人看起来位于环内：
 *   - 上半图（backHalf，行 0..15）加到 GameScene.shadowLayer（在敌人/角色之后）
 *   - 下半图（this，行 16..31）加到 GameScene.weaponLayer（在墙和角色之上）
 * 中心比格子中心高 6px（cy = tileCenter.y - 6）以套住敌人身体；DURATION=0.42s，16 帧完整转一圈。
 * 若改成别的环刃贴图：保持 32×32 帧、水平排列；调旋转速度改 DURATION，调大小/淡出看 update() 的 s/alpha。
 */
public class HeroRing extends Image {

    private static final int CELL = 32;
    private static final int HALF = 16;
    private static final int FRAMES = 16;
    private static final float DURATION = 0.42f;

    private final Image backHalf;
    private final float cx, cy;
    private float time;
    private int lastFrame = -1;

    public HeroRing(int cell) {
        super("ring_huntress.png");
        PointF c = DungeonTilemap.tileCenterToWorld(cell);
        cx = c.x;
        cy = c.y - 6f; // raise the ring a few pixels so it wraps the enemy's body, not its feet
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

    public static void show(CharSprite target, int cell) {
        if (target == null || target.parent == null) return;
        HeroRing r = new HeroRing(cell);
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
