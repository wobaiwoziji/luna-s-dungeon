package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;
import studio.baka.satoripixeldungeon.ui.QuickSlotButton;

import java.util.ArrayList;

/**
 * 红色信号球点击攻击特效（参考用户录屏 屏幕录制 2026-12-28 125356.mp4）：
 * 点击红球时在目标敌人处（没有可见敌人则在自机前方）<b>先画一个三角</b>，再爆发多段白色斩击 ——
 * 1) <b>画三角过程（用户 2026-12-28 强调的重中之重，参考手绘图 1→2→3 三笔箭头形笔画）</b>：
 *    以目标为中心画一个略扁、略旋转的三角形，三条边按顺序（0→1、1→2、2→0）用 {@link TriEdge}
 *    画成三笔<b>白色箭头形斜划</b>（signal_red_tri_edge.png 64×14：白色渐尖笔画 + 末端箭头）：
 *    每条边 {@link #TRI_EDGE_TIME}=0.08s 用 frame 裁剪从起点画到终点，延迟 0/
 *    {@link #TRI_EDGE_DELAY}=0.10/0.20s，头部有白色亮点 {@link EdgeHead} 跟随；<b>每一笔画完只保持
 *    {@link #TRI_HOLD}=0.05s 就 {@link #TRI_FADE}=0.14s 淡出</b>——第一笔在第二/三笔出现时已消失，
 *    所以三角形不是完整闭合的，只有“画了一笔就消失”的趋势；同时弹出 7 枚白色三角碎片
 *    signal_red_tri_shard.png 向外飞散；
 * 2) 三笔画完后（延迟 {@link #TRI_TOTAL}=0.28s）在目标处爆发多段斩击 ——
 *    <b>整个特效以白色为主（用户要求）</b>：白色斩击光束（冰白辉光）、白色星爆闪光、白色弧形剑气、
 *    白色/冰白火花 + 少量（约 10%）红色火花，约 1.05 秒后消失。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 里点击的球是红色（散球/二连组/三连组都触发）时
 * 调用 {@link #show()}。纯视觉攻击特效（当前红球不造成伤害、不移动；要加伤害在 show 前按目标结算）。
 *
 * <p>素材（脚本 D:\temp\luna-art\make_red_slash_fx.py，全部在 android/src/main/assets/）：
 * <ul>
 *   <li>{@code signal_red_beam.png} 96×18 白色斩击光束（淡紫蓝辉光）：0°/90°/38°/-42° 四道 +
 *       延迟 0.22s 的大斜斩（38°，0.55→1.45 倍）+ 0.34s 的第二道横斩；每道 0.28~0.38s、延迟 0~0.34s；</li>
 *   <li>{@code signal_red_burst.png} 48×48 白/紫八芒星爆：中心延迟 0.12s（0.4→1.15 倍，0.34s，旋转 +30°/s），
 *       第二个延迟 0.32s 稍小并反向旋转；</li>
 *   <li>{@code signal_red_arc.png} 64×24 猩红弧斩：5 条不同角度（-50/20/70/130/200°），延迟 0.10~0.42s，
 *       0.45~0.60s 内放大淡出并缓慢沿角度方向外移；</li>
 *   <li>火花：30 颗 "spark_white.png" 染色（白 25% / 淡粉 0xFFD0D8 15% / 猩红 0xFF3B4E 35% /
 *       暗红 0xD0142E 15% / 深红 0x8E0A18 10%），0~0.55s 延迟，从中心向外喷。</li>
 * </ul>
 *
 * <p>攻击范围（用户需求）：<b>以自机为中心的 3 格（不含自机所在格）</b>——{@link #ATTACK_RANGE}=3，
 * 所有存活、可见（heroFOV）、与自机切比雪夫距离 &lt;= 3 的 ENEMY 敌人都算目标（{@link #targetsInRange}）。
 * {@link #show()} 在每个目标敌人处各爆发一份斩击特效；范围内没有敌人时则以自机面向方向前方 20px 为中心
 * 播一份。全部加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）；伤害/击飞见 {@code RedOrbAttack}。
 * 改法同 SignalSlashFx：时长/大小改 TimedFx 参数，形状改素材脚本；
 * {@link #pickTarget}（带 maxDist）仍供黄球瞬身选目标用（黄球范围 5 格，见 YellowOrbDash.ATTACK_RANGE）。
 */
public class SignalRedSlashFx {

    /** 整体特效参考时长（秒）：三角 0.27s + 最后一条红弧 0.42+0.60s ≈ 1.29s 结束。 */
    public static final float DURATION = 1.35f;

    /** 红球攻击范围：以自机为中心的 3 格（不含自机）：与自机切比雪夫 distance ≤ 3。 */
    public static final int ATTACK_RANGE = 3;

    // ---- 画三角参数（用户 2026-12-28 强调点击红球最主要的是“画三角的过程”；
    //      每笔画完很快消失，三角形不完整，呈 1→2→3 三笔箭头形白色笔画依次划过的趋势）----
    /** 每条边“画”出来的时长（秒）。 */
    public static final float TRI_EDGE_TIME = 0.08f;
    /** 相邻两笔的启动间隔（秒）：三笔依次在 0 / 0.10 / 0.20s 开始。 */
    public static final float TRI_EDGE_DELAY = 0.10f;
    /** 每一笔画完后保持的时长（秒），随后 TRI_FADE 内淡出（第一笔在第三笔出现时已消失）。 */
    public static final float TRI_HOLD = 0.05f;
    /** 每笔淡出时长（秒）。 */
    public static final float TRI_FADE = 0.14f;
    /** 三笔全部画完的总时长（秒）= 2 * TRI_EDGE_DELAY + TRI_EDGE_TIME = 0.28s；之后才爆发斩击。 */
    public static final float TRI_TOTAL = TRI_EDGE_DELAY * 2f + TRI_EDGE_TIME;
    /** 三角形外接半径（px，纵向压扁 0.8 模拟地面透视）。 */
    private static final float TRI_RADIUS = 26f;

    /** 范围内全部可命中目标：存活 ENEMY、在 heroFOV 内且与自机距离 ≤ ATTACK_RANGE（不含自机）。 */
    public static ArrayList<Mob> targetsInRange(Hero hero) {
        ArrayList<Mob> list = new ArrayList<>();
        if (hero == null || Dungeon.level == null) return list;
        for (Mob m : Dungeon.level.mobs) {
            if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
            if (m.pos == hero.pos) continue;
            if (Dungeon.level.distance(hero.pos, m.pos) > ATTACK_RANGE) continue;
            if (!Dungeon.level.heroFOV[m.pos]) continue;   // 只打可见敌人（避免伤害数字显示在隐藏精灵上看不到）
            list.add(m);
        }
        return list;
    }

    /** 点击红色信号球时调用：在以自机为中心 3 格内的每个目标敌人处爆发斩击特效；无目标则播在自机前方。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        CharSprite hs = hero.sprite;
        if (hs == null) return;

        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : hs.parent;
        if (layer == null) return;

        ArrayList<Mob> targets = targetsInRange(hero);
        if (!targets.isEmpty()) {
            for (Mob m : targets) {
                PointF tc = DungeonTilemap.tileCenterToWorld(m.pos);
                spawnTriangleThenSlash(layer, tc.x, tc.y - 3f);
            }
        } else {
            PointF c = hs.center();
            boolean left = hs.facingLeft();
            spawnTriangleThenSlash(layer, c.x + (left ? -20f : 20f), c.y - 2f);
        }
    }

    /**
     * 先“画三角”（三条边依次露出 + 头部亮点 + 碎片），三边画完（TRI_TOTAL）后保持 TRI_HOLD 再淡出，
     * 同时用基延迟 TRI_TOTAL 调用 {@link #spawnAt(Group, float, float, float)} 爆发斩击。
     */
    private static void spawnTriangleThenSlash(Group layer, float tx, float ty) {
        // 三角形三个顶点：围绕目标中心，随机轻微旋转，纵向 ×0.8 压扁。
        // 顶点顺序按用户手绘图：左下(145°) → 上(-95°) → 右下(25°) →
        // 三笔依次为 #1 左下→上（向右上）、#2 上→右下（向右下）、#3 右下→左下（向左）。
        float rot = Random.Float(-10f, 10f);
        float[] baseAng = {145f, -95f, 25f};
        float[] px = new float[3], py = new float[3];
        for (int k = 0; k < 3; k++) {
            float a = (float) Math.toRadians(baseAng[k] + rot);
            px[k] = tx + (float) Math.cos(a) * TRI_RADIUS;
            py[k] = ty + (float) Math.sin(a) * TRI_RADIUS * 0.8f;
        }
        // 三条边按顺序画：0→1, 1→2, 2→0
        for (int i = 0; i < 3; i++) {
            int j = (i + 1) % 3;
            float delay = i * TRI_EDGE_DELAY;
            layer.add(new TriEdge(px[i], py[i], px[j], py[j], delay));
            layer.add(new EdgeHead(px[i], py[i], px[j], py[j], delay));
        }
        // 三角碎片：白/粉小三角向外飞散（延迟到三角画完）
        int shards = 7;
        for (int i = 0; i < shards; i++) {
            float a = (float) Math.toRadians(Random.Float(0f, 360f));
            float sp = Random.Float(45f, 110f);
            layer.add(new Shard(tx + Random.Float(-8f, 8f), ty + Random.Float(-6f, 6f),
                    (float) Math.cos(a) * sp, (float) Math.sin(a) * sp - 10f,
                    Random.Float(0f, 360f), Random.Float(30f, 90f),
                    Random.Float(0.30f, 0.50f), TRI_TOTAL + Random.Float(0f, 0.05f)));
        }
        // 三角画完 → 延迟 TRI_TOTAL 爆发原有多段斩击
        spawnAt(layer, tx, ty, TRI_TOTAL);
    }

    /** 在指定格子处播一份斩击特效（剑意球释放剑气时复用）。 */
    public static void showAtCell(int cell) {
        if (Dungeon.hero == null || Dungeon.level == null || Dungeon.hero.sprite == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : Dungeon.hero.sprite.parent;
        if (layer == null) return;
        PointF tc = DungeonTilemap.tileCenterToWorld(cell);
        spawnAt(layer, tc.x, tc.y - 3f);
    }

    /** 在世界坐标 (tx,ty) 处播一份斩击特效（剑意球无目标时在自机前方播）。 */
    public static void showAtWorld(float tx, float ty) {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : Dungeon.hero.sprite.parent;
        if (layer == null) return;
        spawnAt(layer, tx, ty);
    }

    /** 在 (tx,ty) 处生成一份完整的红球斩击特效（无延迟；保留给旧调用）。 */
    private static void spawnAt(Group layer, float tx, float ty) {
        spawnAt(layer, tx, ty, 0f);
    }

    /** 在 (tx,ty) 处生成一份完整的红球斩击特效（6 光束 + 2 星爆 + 5 猩红弧斩 + 30 火花），整体延迟 baseDelay。 */
    private static void spawnAt(Group layer, float tx, float ty, float baseDelay) {
        // 1) 多方向白色斩击光束（淡紫蓝辉光）
        float[][] beams = {
                // angle, delay, dur, scale0, scale1, fadeStart
                {0f, 0.00f, 0.30f, 0.45f, 1.15f, 0.55f},
                {90f, 0.06f, 0.28f, 0.40f, 1.05f, 0.55f},
                {38f, 0.10f, 0.30f, 0.40f, 1.10f, 0.55f},
                {-42f, 0.14f, 0.30f, 0.40f, 1.05f, 0.55f},
                {38f, 0.22f, 0.38f, 0.55f, 1.45f, 0.62f},   // 大斜斩
                {0f, 0.34f, 0.30f, 0.60f, 1.30f, 0.58f},    // 第二道横斩
        };
        for (float[] b : beams) {
            layer.add(new TimedFx("signal_red_beam.png",
                    tx + Random.Float(-2f, 2f), ty + Random.Float(-2f, 2f),
                    baseDelay + b[1], b[2], b[3], b[4], b[0], b[5]));
        }

        // 2) 白/紫星爆闪光（两次）
        TimedFx burst1 = new TimedFx("signal_red_burst.png", tx, ty,
                baseDelay + 0.12f, 0.34f, 0.40f, 1.15f, 0f, 0.35f);
        burst1.spin = 30f;
        layer.add(burst1);
        TimedFx burst2 = new TimedFx("signal_red_burst.png", tx - 4f, ty + 1f,
                baseDelay + 0.32f, 0.30f, 0.50f, 1.00f, 22f, 0.35f);
        burst2.spin = -40f;
        layer.add(burst2);

        // 3) 白色弧斩（5 条不同角度；signal_red_arc.png 已改为纯白）
        float[] arcAngles = {-50f, 20f, 70f, 130f, 200f};
        float[] arcDelays = {0.10f, 0.16f, 0.22f, 0.30f, 0.42f};
        for (int i = 0; i < arcAngles.length; i++) {
            float rad = (float) Math.toRadians(arcAngles[i]);
            TimedFx arc = new TimedFx("signal_red_arc.png",
                    tx + Random.Float(-5f, 5f), ty + Random.Float(-5f, 5f),
                    baseDelay + arcDelays[i], 0.45f + (i % 2) * 0.15f, 0.60f, 1.25f, arcAngles[i], 0.20f);
            arc.vx = (float) Math.cos(rad) * 16f;
            arc.vy = (float) Math.sin(rad) * 16f;
            layer.add(arc);
        }

        // 4) 火花（用户要求：整个特效白色，只伴随一点点红色火花）：
        //    白 60% / 冰白 30% / 红 6% / 深红 4%
        int[] cols = {0xFFFFFF, 0xE6EEFF, 0xE63B4E, 0xC4141C};
        float[] weights = {0.60f, 0.30f, 0.06f, 0.04f};
        int count = 30;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float sp = Random.Float(26f, 82f);
            float delay = baseDelay + Random.Float(0f, 0.55f);
            float vx = (float) Math.cos(ang) * sp;
            float vy = (float) Math.sin(ang) * sp * 0.8f - 8f;
            float pick = Random.Float();
            float acc = 0f;
            int col = cols[0];
            for (int c = 0; c < cols.length; c++) {
                acc += weights[c];
                if (pick <= acc) {
                    col = cols[c];
                    break;
                }
            }
            layer.add(new Spark(tx + Random.Float(-4f, 4f), ty + Random.Float(-4f, 4f),
                    vx, vy, Random.Float(0.25f, 0.55f), delay, col));
        }
    }

    /**
     * 单选目标（供黄球 {@code YellowOrbDash} 用，带最大距离 maxDist）：优先上次目标，否则视野内
     * （heroFOV）最近且距离 ≤ maxDist 的存活 ENEMY 敌人。
     *
     * <p>注意：只选<b>可见</b>目标（heroFOV）——之前为了“门后突袭”改成允许打关着的门后的敌人，
     * 但那样的敌人精灵是隐藏的：伤害照扣、伤害数字显示在隐藏精灵上，玩家只看到剑气、看不到敌人、
     * 也看不到任何伤害数字（误以为“点击红球没伤害”）。“敌人开门”的场景已由
     * {@code Door.enter} 开门即 {@code Dungeon.observe()} 修复：门一开视野重算、敌人立刻显示。
     */
    public static Mob pickTarget(Hero hero, int maxDist) {
        Char last = QuickSlotButton.lastTarget;
        if (last instanceof Mob && isTargetable(hero, (Mob) last)
                && Dungeon.level.distance(hero.pos, last.pos) <= maxDist) {
            return (Mob) last;
        }
        Mob best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (!isTargetable(hero, m)) continue;
            int d = Dungeon.level.distance(hero.pos, m.pos);
            if (d <= maxDist && d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        return best;
    }

    /** 是否可作为目标：存活 ENEMY 且在 heroFOV 内（可见）；隐藏的敌人不选，避免打空气看不到伤害数字。 */
    public static boolean isTargetable(Hero hero, Mob m) {
        if (hero == null || m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) return false;
        return Dungeon.level.heroFOV[m.pos];
    }

    /**
     * 三角形的一条边（“画三角”的核心）：signal_red_tri_edge.png 64×14 白色箭头形笔画，按边方向旋转/拉伸，
     * 用 frame 从左到右逐段裁剪露出（从起点画到终点，TRI_EDGE_TIME），画完保持 TRI_HOLD 后 TRI_FADE 内淡出。
     * 锚点：起点 = 边起点 (x1,y1)，origin(0, h/2) 让图像沿 +x 方向延伸并围绕起点旋转。
     */
    private static class TriEdge extends Image {
        private final float texW, texH;
        private float delay, life = 0f;
        private boolean fullyDrawn = false;

        TriEdge(float x1, float y1, float x2, float y2, float delay) {
            super("signal_red_tri_edge.png");
            this.delay = delay;
            this.texW = width;
            this.texH = height;
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.hypot(dx, dy);
            origin.set(0f, texH / 2f);
            angle = (float) Math.toDegrees(Math.atan2(dy, dx));
            scale.set(len / texW, 0.68f);
            x = x1;
            y = y1 - origin.y;
            alpha(0f);
            setReveal(0.001f);
        }

        /** 只露出贴图左侧 p 比例（uv 裁剪），但顶点宽度保持整条边长（不拉伸已画部分）。 */
        private void setReveal(float p) {
            float pp = Math.max(0.001f, Math.min(1f, p));
            frame(new RectF(0f, 0f, pp, 1f));
            width = texW;
            height = texH;
            updateVertices();
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life < TRI_EDGE_TIME) {
                setReveal(life / TRI_EDGE_TIME);   // 沿边逐步“画”出来
                alpha(1f);
                return;
            }
            if (!fullyDrawn) {
                fullyDrawn = true;
                setReveal(1f);
            }
            float after = life - TRI_EDGE_TIME;
            if (after < TRI_HOLD) {
                alpha(1f);
            } else {
                float f = (after - TRI_HOLD) / TRI_FADE;
                if (f >= 1f) {
                    killAndErase();
                    return;
                }
                alpha(1f - f);
            }
        }
    }

    /** 画三角时跟随在笔触头部的白色亮点（spark_white.png 放大 2.2 倍），到终点后短暂淡出。 */
    private static class EdgeHead extends Image {
        private final float x1, y1, x2, y2;
        private float delay, life = 0f;

        EdgeHead(float x1, float y1, float x2, float y2, float delay) {
            super("spark_white.png");
            hardlight(0xFFFFFF);
            origin.set(width / 2f, height / 2f);
            scale.set(2.2f, 2.2f);
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.delay = delay;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            float p = Math.min(1f, life / TRI_EDGE_TIME);
            x = x1 + (x2 - x1) * p - origin.x;
            y = y1 + (y2 - y1) * p - origin.y;
            alpha(p < 1f ? 1f : Math.max(0f, 1f - (life - TRI_EDGE_TIME) / 0.06f));
            if (life >= TRI_EDGE_TIME + 0.06f) killAndErase();
        }
    }

    /** 三角笔画过时向外飞散的白色小三角碎片（signal_red_tri_shard.png）。 */
    private static class Shard extends Image {
        private final float vx, vy, maxLife, spin;
        private float delay, life = 0f;

        Shard(float x, float y, float vx, float vy, float rotDeg, float spin, float maxLife, float delay) {
            super("signal_red_tri_shard.png");
            origin.set(width / 2f, height / 2f);
            this.x = x - origin.x;
            this.y = y - origin.y;
            angle = rotDeg;
            scale.set(1.1f);
            this.vx = vx;
            this.vy = vy;
            this.spin = spin;
            this.maxLife = maxLife;
            this.delay = delay;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= maxLife) {
                killAndErase();
                return;
            }
            float p = life / maxLife;
            x += vx * Game.elapsed;
            y += vy * Game.elapsed;
            angle += spin * Game.elapsed;
            alpha(1f - p * p);
            float s = 1.1f * (1f - 0.4f * p);
            scale.set(s);
        }
    }

    /** 通用延迟定时特效（与 SignalSlashFx.TimedFx 相同）：延迟后出现，ease-out 放大，后段淡出。 */
    private static class TimedFx extends Image {
        private float delay;
        private final float dur, s0, s1, rotDeg, fadeStart;
        private final float baseX, baseY;
        private float life = 0f;
        float vx = 0f, vy = 0f;
        float spin = 0f;

        TimedFx(String tex, float cx, float cy, float delay, float dur,
                float s0, float s1, float rotDeg, float fadeStart) {
            super(tex);
            this.delay = delay;
            this.dur = dur;
            this.s0 = s0;
            this.s1 = s1;
            this.rotDeg = rotDeg;
            this.fadeStart = fadeStart;
            this.baseX = cx;
            this.baseY = cy;
            origin.set(width / 2f, height / 2f);
            x = cx - origin.x;
            y = cy - origin.y;
            angle = rotDeg;
            scale.set(s0);
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = 1f - (1f - p) * (1f - p);
            float s = s0 + (s1 - s0) * e;
            scale.set(s);
            angle = rotDeg + spin * life;
            x = baseX + vx * life - origin.x;
            y = baseY + vy * life - origin.y;
            float a;
            if (fadeStart <= 0f) {
                a = 1f - p;
            } else if (p <= fadeStart) {
                a = 1f;
            } else {
                a = 1f - (p - fadeStart) / (1f - fadeStart);
            }
            alpha(Math.max(0f, a));
        }
    }

    /** 带延迟的染色火花粒子（"spark_white.png" + hardlight）。 */
    private static class Spark extends Image {
        private final float vx, vy, maxLife;
        private float delay;
        private float life = 0f;

        Spark(float x, float y, float vx, float vy, float maxLife, float delay, int color) {
            super("spark_white.png");
            if (color != 0xFFFFFF) hardlight(color);
            origin.set(width / 2f, height / 2f);
            this.x = x - width / 2f;
            this.y = y - height / 2f;
            this.vx = vx;
            this.vy = vy;
            this.maxLife = maxLife;
            this.delay = delay;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= maxLife) {
                killAndErase();
                return;
            }
            float p = life / maxLife;
            x += vx * Game.elapsed;
            y += vy * Game.elapsed;
            alpha(1f - p * p);
            float s = 1f - 0.55f * p;
            scale.set(s, s);
        }
    }
}
