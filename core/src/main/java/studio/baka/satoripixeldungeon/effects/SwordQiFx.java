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
import studio.baka.satoripixeldungeon.mechanics.Ballistica;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

import java.util.ArrayList;

/**
 * 剑意球释放的剑气特效（用户需求：点击剑意球<b>向前方/朝选中的攻击对象</b>释放一个
 * <b>白色月牙形状的剑气</b>，有剑气移动动画；飞到敌人身上时命中敌人并触发受击反馈）。
 *
 * <p>行为（类似投掷物品，可选择攻击对象）：
 * <ul>
 *   <li>目标选择由 {@code SwordIntent.attack} 决定：优先玩家点选的 {@code QuickSlotButton.lastTarget}
 *       （活着、ENEMY、在 heroFOV 内、距离 ≤ {@link #RANGE_TILES}=20、投掷路径无墙阻挡），否则视野内最近
 *       满足条件的敌人；没有可见目标时朝自机面向方向直飞最多 {@link #FORWARD_TILES}=20 格（撞墙前停）。</li>
 *   <li>素材：白色月牙 {@code signal_slash_wave.png}（96×40，纯白 + 冰白边缘，生成脚本
 *       D:\temp\luna-art\make_yellow_slash_fx.py），一次只发射<b>一个月牙</b>；尺寸较小
 *       （{@link #SCALE_START}=0.28 → {@link #SCALE_END}=0.36，约 27→35px 宽，用户反馈第一版太大）。</li>
 *   <li>飞行：从自机中心沿 {@link Ballistica} 投掷物路径（{@code MAGIC_BOLT}：撞墙停墙前、遇第一个角色即停）
 *       飞向目标/碰撞格中心，速度 {@link #SPEED}=380px/s，有移动动画（月牙凸面朝飞行方向，位置随飞行线性推进）；
 *       攻击范围 {@link #RANGE_TILES}=20 格，不能穿墙打下一个房间的敌人。</li>
 *   <li>命中（2026-12-29 用户需求：<b>剑气可穿透敌人但不能穿墙</b>）：沿路径经过的每个存活 ENEMY
 *       都会调用一次 {@link HitListener#onHit(Mob)}（同一敌人只结算一次），剑气继续飞行直到路径终点
 *       （被墙/不可通行地形挡住或达到 20 格射程）；由 SwordIntent 先触发受击反馈
 *       {@code HeroSprite.onAttackHit(mob)} 再结算伤害；{@link #MIN_FLIGHT}=0.10s 下限保证短距离也能看到飞行。</li>
 * </ul>
 * 加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）。
 *
 * <p>改法：形状换素材；大小改 SCALE_START/SCALE_END；速度改 SPEED；无目标射程改 FORWARD_TILES；
 * 命中判定在 Crescent.update 里按 cells 与投影距离 triggered 循环。
 */
public class SwordQiFx {

    /** 月牙飞行速度（px/s）。 */
    public static final float SPEED = 380f;
    /** 剑气攻击范围（格，用户需求）：最远 20 格（自机到目标的切比雪夫距离 ≤ 20）。 */
    public static final int RANGE_TILES = 20;
    /** 无可见目标时朝面向方向直飞的格数（同样不超过攻击范围 20 格）。 */
    public static final int FORWARD_TILES = RANGE_TILES;
    /** 月牙初始 / 到达缩放（tile=16px；0.28→0.36 ≈ 27→35px 宽，约 1.7~2.2 格）。 */
    public static final float SCALE_START = 0.28f;
    public static final float SCALE_END = 0.36f;
    /** 短距离最小飞行时间（秒），保证贴身也有可见的移动动画。 */
    private static final float MIN_FLIGHT = 0.10f;
    private static final float TILE_PX = 16f;

    /** 剑气命中回调（在渲染线程 update 中触发；穿透路径上每个敌人各调用一次，同一敌人不重复）。 */
    public interface HitListener {
        void onHit(Mob mob);
    }

    private static class Cell { int cell; float proj; }

    /**
     * 朝指定目标格发射白色月牙剑气（目标选择在 SwordIntent.attack 里完成：优先玩家点选敌人）。
     * 直线路径沿 {@link Ballistica} 取格，飞行到目标格中心；经过路径上每个存活 ENEMY 时回调 listener。
     */
    public static void launchAt(Hero hero, int targetCell, HitListener listener) {
        launchAt(hero, targetCell, listener, 0f);
    }

    /** 同上，延迟 delay 秒后出现（强化状态消除剑意球时额外剑气用错峰发射）。 */
    public static void launchAt(Hero hero, int targetCell, HitListener listener, float delay) {
        if (hero == null || hero.sprite == null || Dungeon.level == null) return;
        if (targetCell < 0 || targetCell >= Dungeon.level.length() || targetCell == hero.pos) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hero.sprite.parent;
        if (layer == null) return;

        PointF from = hero.sprite.center();

        // 2026-12-29：可穿透敌人、不能穿墙——只用 STOP_TERRAIN 取直线路径（不因敌人停下），
        // 从自机沿 hero→targetCell 方向一直取到墙/不可通行格前或 20 格射程上限，
        // 路径上的前后敌人都会被“命中判定”依次命中。
        Ballistica line = new Ballistica(hero.pos, targetCell, Ballistica.STOP_TERRAIN);
        ArrayList<Integer> pathCells = new ArrayList<>();
        for (int i = 1; i < line.path.size(); i++) {
            int cell = line.path.get(i);
            if (cell == hero.pos) continue;
            // 不能穿墙：遇到墙/不可通行格立即停止，墙后的敌人不会被剑气命中
            if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) break;
            pathCells.add(cell);
            if (pathCells.size() >= RANGE_TILES) break;
        }
        if (pathCells.isEmpty()) return;
        // 剑气飞到最后一个合法格（墙前或射程尽头）后消失，穿透途中命中所有敌人。
        int lastCell = pathCells.get(pathCells.size() - 1);
        PointF tc = DungeonTilemap.tileCenterToWorld(lastCell);
        float ex = tc.x;
        float ey = tc.y - 2f;
        ArrayList<Cell> cells = new ArrayList<>();
        for (int cell : pathCells) {
            PointF cc = DungeonTilemap.tileCenterToWorld(cell);
            cells.add(makeCell(cell, from, cc.x, cc.y, ex - from.x, ey - from.y));
        }
        spawn(layer, from.x, from.y - 2f, ex, ey, cells, listener, false, delay);
    }

    /**
     * 没有可见目标时：朝自机面向方向（sprite.facingLeft() ? 左 : 右）发射白色月牙剑气，
     * 直飞最多 {@link #FORWARD_TILES} 格（撞墙/不可通行格前停止）。
     */
    public static void launchForward(Hero hero, HitListener listener) {
        launchForward(hero, listener, 0f);
    }

    /** 同上，延迟 delay 秒后出现。 */
    public static void launchForward(Hero hero, HitListener listener, float delay) {
        if (hero == null || hero.sprite == null || Dungeon.level == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hero.sprite.parent;
        if (layer == null) return;

        int w = Dungeon.level.width();
        int len = Dungeon.level.length();
        int hx = hero.pos % w, hy = hero.pos / w;
        int dir = hero.sprite.facingLeft() ? -1 : 1;
        ArrayList<Cell> cells = new ArrayList<>();
        for (int step = 1; step <= FORWARD_TILES; step++) {
            int nx = hx + dir * step;
            if (nx < 0 || nx >= w) break;
            int cell = hy * w + nx;
            if (cell < 0 || cell >= len) break;
            if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) break;
            cells.add(new Cell());
            cells.get(cells.size() - 1).cell = cell;
        }
        if (cells.isEmpty()) return;

        PointF from = hero.sprite.center();
        PointF tc = DungeonTilemap.tileCenterToWorld(cells.get(cells.size() - 1).cell);
        float ex = tc.x;
        float ey = from.y - 2f;
        for (Cell c : cells) {
            PointF cc = DungeonTilemap.tileCenterToWorld(c.cell);
            makeCellInPlace(c, from, cc.x, cc.y, ex - from.x, ey - from.y);
        }
        spawn(layer, from.x, from.y - 2f, ex, ey, cells, listener, true, delay);
    }

    private static Cell makeCell(int cell, PointF from, float cx, float cy, float dx, float dy) {
        Cell c = new Cell();
        c.cell = cell;
        makeCellInPlace(c, from, cx, cy, dx, dy);
        return c;
    }

    /** 投影距离：该格中心在飞行方向上的像素距离（用于到达判定）。 */
    private static void makeCellInPlace(Cell c, PointF from, float cx, float cy, float dx, float dy) {
        float len = (float) Math.hypot(dx, dy);
        float proj = len < 0.001f ? 0f : ((cx - from.x) * dx + (cy - from.y) * dy) / len;
        // 稍提前 2px 触发，避免恰好到达时被跳过
        if (proj > 2f) proj -= 2f;
        c.proj = Math.max(0f, proj);
    }

    private static void spawn(Group layer, float sx, float sy, float ex, float ey,
                              ArrayList<Cell> cells, HitListener listener, boolean horizontal, float delay) {
        float dx = ex - sx;
        float dy = ey - sy;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 1f) return;
        float dur = Math.max(MIN_FLIGHT, dist / SPEED);
        // 月牙纹理凸面朝上 (0,-1)：顺时针旋转 90°+方向角 让凸面朝飞行方向
        float rot = 90f + (float) Math.toDegrees(Math.atan2(dy, dx));
        // 起点向飞行方向挪 6px，避免月牙压在自机身上；各格投影距离相应减 6px
        float ux = dx / dist, uy = dy / dist;
        for (Cell c : cells) c.proj = Math.max(0f, c.proj - 6f);
        layer.add(new Crescent(sx + ux * 6f, sy + uy * 6f, ex, ey, dur, rot, cells, listener, delay));
    }

    /** 单个白色月牙：直线飞到终点；路径上每格敌人到达时触发一次命中回调（可穿透多个敌人），末端淡出。 */
    private static class Crescent extends Image {
        private final PointF start, end;
        private final float dur, rotDeg, dist;
        private final ArrayList<Cell> cells;
        private final HitListener listener;
        private final boolean[] fired;
        private final ArrayList<Mob> hitMobs = new ArrayList<>();
        private float life = 0f;
        private float delay;

        Crescent(float sx, float sy, float ex, float ey, float dur, float rotDeg,
                 ArrayList<Cell> cells, HitListener listener, float delay) {
            super("signal_slash_wave.png");
            this.delay = delay;
            this.start = new PointF(sx, sy);
            this.end = new PointF(ex, ey);
            this.dur = dur;
            this.rotDeg = rotDeg;
            this.cells = cells;
            this.listener = listener;
            this.fired = new boolean[cells.size()];
            this.dist = (float) Math.hypot(ex - sx, ey - sy);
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
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);   // 延迟期间隐藏，到点出现
                return;
            }
            life += Game.elapsed;
            float p = Math.min(1f, life / dur);
            // 线性飞行（开始不加速，保证到达靶子的时机准确）
            float cx = start.x + (end.x - start.x) * p;
            float cy = start.y + (end.y - start.y) * p;
            scale.set(SCALE_START + (SCALE_END - SCALE_START) * p);
            x = cx - origin.x;
            y = cy - origin.y;
            // 到达前保持不透明，最后 15% 淡出
            alpha(p < 0.85f ? 1f : Math.max(0f, 1f - (p - 0.85f) / 0.15f));

            // 2026-12-29：剑气穿透敌人——沿路径依次对经过的每个存活 ENEMY 触发命中回调并继续飞行；
            // 同一敌人只命中一次；路径本身最多取到墙前/20 格，所以不会穿墙。
            float traveled = dist * p;
            for (int i = 0; i < cells.size(); i++) {
                if (fired[i]) continue;
                Cell c = cells.get(i);
                if (traveled + 0.001f < c.proj) continue;
                fired[i] = true;
                hitEnemyAt(c.cell);
            }

            if (life >= dur) {
                // 终点兜底：投影/移动误差漏掉的路径格按顺序补齐命中
                for (int i = 0; i < cells.size(); i++) {
                    if (fired[i]) continue;
                    fired[i] = true;
                    hitEnemyAt(cells.get(i).cell);
                }
                killAndErase();
            }
        }

        private void hitEnemyAt(int cell) {
            Char ch = Actor.findChar(cell);
            if (ch instanceof Mob && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
                Mob m = (Mob) ch;
                if (hitMobs.contains(m)) return;
                hitMobs.add(m);
                if (listener != null) listener.onHit(m);
            }
        }
    }
}
