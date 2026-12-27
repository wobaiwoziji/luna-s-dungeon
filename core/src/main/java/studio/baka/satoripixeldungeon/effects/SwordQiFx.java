package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

/**
 * 剑意球释放的剑气特效（用户需求：就是<b>白色月牙形状的一个剑气</b>，不要红球那种多光束/猩红弧斩）。
 *
 * <p>素材复用白色月牙 {@code signal_slash_wave.png}（96×40，纯白 + 冰白边缘，生成脚本
 * D:\temp\luna-art\make_yellow_slash_fx.py）——一次只发射<b>一个月牙</b>：从自机中心朝目标格
 * （无目标时朝面向方向前方 5 格）飞行，凸面朝飞行方向，约 0.12~0.30s 到达并淡出；
 * 加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）。
 *
 * <p>改法：形状换素材；飞行速度改 {@link #SPEED}；月牙大小改 {@link #SCALE_START}/{@link #SCALE_END}；
 * 淡出时机改 Crescent.update 里的 fadeStart。
 */
public class SwordQiFx {

    /** 月牙飞行速度（px/s）。 */
    public static final float SPEED = 520f;
    /** 月牙初始 / 到达缩放（tile=16px，96px 纹理 ×0.45 ≈ 2.7 格宽）。 */
    public static final float SCALE_START = 0.45f;
    public static final float SCALE_END = 0.62f;

    /** 朝面前方向前方飞行的距离（px）：5 格。 */
    private static final float FORWARD_DIST = 5 * 16f;

    /**
     * 发射一个月牙剑气：从自机中心飞向 targetCell 格中心；targetCell &lt; 0 时朝面向方向前方 5 格飞。
     */
    public static void launch(int targetCell) {
        if (Dungeon.hero == null || Dungeon.level == null || Dungeon.hero.sprite == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : Dungeon.hero.sprite.parent;
        if (layer == null) return;

        PointF from = Dungeon.hero.sprite.center();
        PointF to;
        boolean left = Dungeon.hero.sprite.facingLeft();
        if (targetCell >= 0) {
            to = DungeonTilemap.tileCenterToWorld(targetCell);
            to.y -= 2f;
        } else {
            to = new PointF(from.x + (left ? -FORWARD_DIST : FORWARD_DIST), from.y - 2f);
        }

        float dx = to.x - from.x;
        float dy = to.y - from.y;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 1f) {
            dx = left ? -1f : 1f;
            dy = 0f;
            dist = FORWARD_DIST;
            to = new PointF(from.x + dx * dist, from.y - 2f);
        }
        float dur = Math.max(0.12f, Math.min(0.30f, dist / SPEED));
        // 月牙纹理凸面朝上 (0,-1)：顺时针旋转 90°+方向角 让凸面朝飞行方向
        float rot = 90f + (float) Math.toDegrees(Math.atan2(dy, dx));
        layer.add(new Crescent(from.x + dx / dist * 12f, from.y + dy / dist * 12f,
                to.x, to.y, dur, rot));
    }

    /** 单个白色月牙：从起点直线飞到终点，先放大后淡出。 */
    private static class Crescent extends Image {
        private final PointF start, end;
        private final float dur, rotDeg;
        private float life = 0f;

        Crescent(float sx, float sy, float ex, float ey, float dur, float rotDeg) {
            super("signal_slash_wave.png");
            this.start = new PointF(sx, sy);
            this.end = new PointF(ex, ey);
            this.dur = dur;
            this.rotDeg = rotDeg;
            origin.set(width / 2f, height / 2f);
            angle = rotDeg;
            scale.set(SCALE_START);
            x = sx - origin.x;
            y = sy - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = p * p * (3f - 2f * p);   // smoothstep
            float cx = start.x + (end.x - start.x) * e;
            float cy = start.y + (end.y - start.y) * e;
            scale.set(SCALE_START + (SCALE_END - SCALE_START) * e);
            x = cx - origin.x;
            y = cy - origin.y;
            // 前 65% 保持不透明，之后淡出
            alpha(p < 0.65f ? 1f : Math.max(0f, 1f - (p - 0.65f) / 0.35f));
        }
    }
}
