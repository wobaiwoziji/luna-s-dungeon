package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 核心被动“三消蓝球后等待任意三消”的持续角色特效（用户 2026-12-28 需求）：
 * 三消过蓝色信号球（{@code SignalOrbs.isBlueTripleReady()} == true）后，角色身边持续有
 * <b>雾气缭绕</b> + <b>红色竖线火花粒子</b>，直到下一次任意三消触发剑意状态（blueTripleReady 清零，
 * 进入 swordState）时立即解除。
 *
 * <p>实现：{@link SignalReadyFx} 是一个 Group，加入 {@code GameScene.weaponLayer} 并每帧跟随英雄位置：
 * <ul>
 *   <li>雾气：每 0.07s 在英雄周围（x ±11、y -9..+6）生成 1 个 {@code signal_mist_puff.png}（32×32 白色/冰白柔和雾团），
 *       缓慢上飘外扩（vy -10..-2、vx ±6），0.65~0.95s 内由 0 淡入到 0.38 再淡出，同时从 0.75 倍放大到 1.35 倍；</li>
 *   <li>红色火花竖线：每 0.09s 在英雄周围生成 1 条 {@code signal_red_spark_line.png}（3×14 红色竖线，顶部亮头），
 *       向上飘（vy -22..-36、vx ±4），0.35~0.55s 内淡出，纵向略拉长；</li>
 *   <li>解除：update 每帧检查 {@code SignalOrbs.isBlueTripleReady()} 与英雄存活；一旦为 false
 *       （任意三消触发剑意状态 / exitSwordState / reset）调用 {@link #stop()} → 整个 Group 立即 killAndErase，
 *       雾团与红色火花一并消失。</li>
 * </ul>
 * 入口：{@code SignalOrbBar.onClick} 设置 blueTripleReady=true 后调用 {@code SignalReadyFx.start()}；
 * 触发剑意状态时调用 {@code SignalReadyFx.stop()}；{@code SignalOrbBar.update()} 每帧在 blueTripleReady 为 true
 * 且 {@link #current} 为空时自动 {@code start()}（读档/切层恢复）。贴图脚本
 * D:\temp\luna-art\make_blue_triple_ready_fx.py。
 */
public class SignalReadyFx extends Group {

    /** 当前存活的持续特效实例（单例）；不存在/已销毁时为 null。 */
    public static SignalReadyFx current = null;

    /** 雾团生成间隔（秒）与红色火花竖线生成间隔（秒）。 */
    private static final float MIST_INTERVAL = 0.07f;
    private static final float RED_SPARK_INTERVAL = 0.09f;

    private float mistTimer = 0f;
    private float sparkTimer = 0f;

    /** 开始（或确保存在）特效：只在 blueTripleReady 且武器层存在时创建。 */
    public static void start() {
        if (!SignalOrbs.isBlueTripleReady()) return;
        if (current != null && current.parent != null && current.exists) return;
        if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.sprite == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : Dungeon.hero.sprite.parent;
        if (layer == null) return;
        SignalReadyFx fx = new SignalReadyFx();
        current = fx;
        layer.add(fx);
    }

    /** 结束并立即移除特效（进入剑意状态 / 状态清零时调用）。 */
    public static void stop() {
        if (current != null) {
            SignalReadyFx fx = current;
            current = null;
            if (fx.parent != null) fx.killAndErase();
            else fx.kill();
        }
    }

    @Override
    public void update() {
        Hero hero = Dungeon.hero;
        if (!SignalOrbs.isBlueTripleReady() || hero == null || !hero.isAlive()
                || hero.sprite == null || !hero.sprite.exists) {
            stop();
            return;
        }
        if (parent == null) {
            if (current == this) current = null;
            return;
        }
        super.update();

        PointF c = hero.sprite.center();
        mistTimer -= Game.elapsed;
        while (mistTimer <= 0f) {
            mistTimer += MIST_INTERVAL;
            add(new MistPuff(c.x, c.y));
        }
        sparkTimer -= Game.elapsed;
        while (sparkTimer <= 0f) {
            sparkTimer += RED_SPARK_INTERVAL;
            add(new RedSparkLine(c.x, c.y));
        }
    }

    /** 一团白色/冰白雾气：出生在英雄周围，缓慢上飘外扩，淡入后淡出。 */
    private static class MistPuff extends Image {
        private final float vx, vy, maxLife, rot0, spin;
        private float life = 0f;

        MistPuff(float cx, float cy) {
            super("signal_mist_puff.png");
            origin.set(width / 2f, height / 2f);
            // 出现在英雄身体周围一圈（略扁的椭圆带），上下左右随机
            float ang = Random.Float(0f, (float) Math.PI * 2f);
            float rx = Random.Float(4f, 11f), ry = Random.Float(3f, 8f);
            this.x = cx + (float) Math.cos(ang) * rx - origin.x;
            this.y = cy + 1f + (float) Math.sin(ang) * ry - origin.y;
            this.vx = Random.Float(-6f, 6f);
            this.vy = Random.Float(-12f, -3f);
            this.maxLife = Random.Float(0.65f, 0.95f);
            this.rot0 = Random.Float(0f, 360f);
            this.spin = Random.Float(-40f, 40f);
            angle = rot0;
            scale.set(Random.Float(0.55f, 0.80f));
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= maxLife) {
                killAndErase();
                return;
            }
            float p = life / maxLife;
            x += vx * Game.elapsed;
            y += vy * Game.elapsed;
            angle = rot0 + spin * life;
            float s = (0.60f + 0.55f * p) * 1.15f;
            scale.set(s);
            // 淡入(0~15%) → 保持 → 淡出(45%~100%)，最高透明度约 0.40
            float env;
            if (p < 0.15f) env = p / 0.15f;
            else if (p < 0.45f) env = 1f;
            else env = Math.max(0f, 1f - (p - 0.45f) / 0.55f);
            alpha(0.40f * env);
        }
    }

    /** 红色竖线火花粒子：在英雄周围向上飘起并淡出。 */
    private static class RedSparkLine extends Image {
        private final float vx, vy, maxLife;
        private float life = 0f;

        RedSparkLine(float cx, float cy) {
            super("signal_red_spark_line.png");
            origin.set(width / 2f, height / 2f);
            this.x = cx + Random.Float(-12f, 12f) - origin.x;
            this.y = cy + Random.Float(-5f, 8f) - origin.y;
            this.vx = Random.Float(-4f, 4f);
            this.vy = Random.Float(-36f, -22f);
            this.maxLife = Random.Float(0.35f, 0.55f);
            scale.set(1.0f, Random.Float(0.8f, 1.2f));
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= maxLife) {
                killAndErase();
                return;
            }
            float p = life / maxLife;
            x += vx * Game.elapsed;
            y += vy * Game.elapsed;
            scale.y = 0.8f + 0.6f * p;
            float a;
            if (p < 0.12f) a = p / 0.12f;
            else a = Math.max(0f, 1f - (p - 0.12f) / 0.88f);
            alpha(a);
        }
    }
}
