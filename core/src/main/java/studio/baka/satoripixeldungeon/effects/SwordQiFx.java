package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

/**
 * 剑意球释放的剑气特效（用户需求：点击剑意球<b>向前方</b>释放一个<b>白色月牙形状的剑气</b>，
 * 有剑气移动动画；飞过敌人身上时命中敌人并触发受击反馈）。
 *
 * <p>素材复用白色月牙 {@code signal_slash_wave.png}（96×40，纯白 + 冰白边缘，生成脚本
 * D:\temp\luna-art\make_yellow_slash_fx.py）——一次只发射<b>一个月牙</b>：从自机中心沿面向方向
 * 直线飞行最多 {@link #MAX_TILES}=5 格（撞墙/不可通行格前停止），凸面朝飞行方向；
 * 飞行速度 {@link #SPEED}=380px/s（每 16px 一格 → 约 0.042s/格，5 格约 0.21s）；
 * 每经过一个敌人格时调用 {@link HitListener#onHit(Mob)}（由 SwordIntent 结算伤害 + 调用
 * HeroSprite.onAttackHit 受击反馈），不会重复命中同一敌人。
 * 加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）。
 *
 * <p>改法：形状换素材；飞行速度改 {@link #SPEED}；射程改 {@link #MAX_TILES}；月牙大小改
 * {@link #SCALE_START}/{@link #SCALE_END}；命中判定在 Crescent.update 里的 cells/traveled 循环。
 */
public class SwordQiFx {

    /** 月牙飞行速度（px/s）。 */
    public static final float SPEED = 380f;
    /** 射程（格）：自机面向方向最多飞 5 格。 */
    public static final int MAX_TILES = 5;
    /** 月牙初始 / 到达缩放（tile=16px，96px 纹理 ×0.45 ≈ 2.7 格宽）。 */
    public static final float SCALE_START = 0.45f;
    public static final float SCALE_END = 0.62f;
    /** 一格像素（与 DungeonTilemap.SIZE 一致）。 */
    private static final float TILE_PX = 16f;

    /** 剑气经过敌人格时的命中回调（在渲染线程 update 中触发，只对存活 ENEMY 调用一次）。 */
    public interface HitListener {
        void onHit(Mob mob);
    }

    /**
     * 点击剑意球时调用：从自机中心沿面向方向（sprite.facingLeft() ? 左 : 右）发射单个白色月牙剑气，
     * 直线飞行最多 {@link #MAX_TILES} 格（墙体/不可通行格前停止），经过敌人格时回调 listener。
     */
    public static void launchForward(Hero hero, HitListener listener) {
        if (hero == null || hero.sprite == null || Dungeon.level == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hero.sprite.parent;
        if (layer == null) return;

        int w = Dungeon.level.width();
        int len = Dungeon.level.length();
        int hx = hero.pos % w, hy = hero.pos / w;
        int dir = hero.sprite.facingLeft() ? -1 : 1;

        // 逐格向前：撞墙（solid）/不可通行 / 出地图边界前停止
        java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
        for (int step = 1; step <= MAX_TILES; step++) {
            int nx = hx + dir * step;
            if (nx < 0 || nx >= w) break;
            int cell = hy * w + nx;
            if (cell < 0 || cell >= len) break;
            if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) break;
            cells.add(cell);
        }
        if (cells.isEmpty()) return;

        PointF from = hero.sprite.center();
        int lastCell = cells.get(cells.size() - 1);
        PointF tc = DungeonTilemap.tileCenterToWorld(lastCell);
        float ex = tc.x;
        float ey = from.y;   // 水平直线飞行（同一行格子中心 y 相同）

        float dist = Math.abs(ex - from.x);
        if (dist < 1f) return;
        float dur = Math.max(0.10f, dist / SPEED);
        int[] cellArr = new int[cells.size()];
        for (int i = 0; i < cellArr.length; i++) cellArr[i] = cells.get(i);
        // 月牙纹理凸面朝上 (0,-1)：向右飞旋转 +90°，向左飞旋转 -90°
        float rot = dir > 0 ? 90f : -90f;
        layer.add(new Crescent(from.x, from.y - 2f, ex, ey - 2f, dur, rot, dir, cellArr, listener));
    }

    /** 单个白色月牙：从自机中心直线飞到射程末端；途中经过敌人格时触发命中回调，末端淡出。 */
    private static class Crescent extends Image {
        private final PointF start, end;
        private final float dur, rotDeg;
        private final int dir;
        private final int[] cells;
        private final HitListener listener;
        private final java.util.HashSet<Integer> hitCells = new java.util.HashSet<>();
        private final float dist;
        private float life = 0f;

        Crescent(float sx, float sy, float ex, float ey, float dur, float rotDeg,
                 int dir, int[] cells, HitListener listener) {
            super("signal_slash_wave.png");
            this.start = new PointF(sx, sy);
            this.end = new PointF(ex, ey);
            this.dur = dur;
            this.rotDeg = rotDeg;
            this.dir = dir;
            this.cells = cells;
            this.listener = listener;
            this.dist = Math.abs(ex - sx);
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
            float p = Math.min(1f, life / dur);
            // 线性的飞行（smoothstep 会让开始太慢、命中时机不对）
            float cx = start.x + (end.x - start.x) * p;
            float cy = start.y + (end.y - start.y) * p;
            scale.set(SCALE_START + (SCALE_END - SCALE_START) * p);
            x = cx - origin.x;
            y = cy - origin.y;
            // 前 70% 保持不透明，之后淡出
            alpha(p < 0.70f ? 1f : Math.max(0f, 1f - (p - 0.70f) / 0.30f));

            // 到达/越过每个敌人格中心时判定命中（每格只判一次）
            float traveled = dist * p;
            for (int i = 0; i < cells.length; i++) {
                int cell = cells[i];
                if (hitCells.contains(cell)) continue;
                float cellDist = (i + 1) * TILE_PX;
                if (traveled + 0.001f < cellDist) continue;
                hitCells.add(cell);
                Char ch = Actor.findChar(cell);
                if (ch instanceof Mob && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
                        && listener != null) {
                    listener.onHit((Mob) ch);
                }
            }

            if (life >= dur) {
                killAndErase();
            }
        }
    }
}
