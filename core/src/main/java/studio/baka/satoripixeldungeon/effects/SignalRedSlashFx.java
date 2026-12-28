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
 * 点击红球时在目标敌人处（没有可见敌人则在自机前方）<b>只做画三角这一套特效</b> ——
 * 1) <b>画三角过程（用户 2026-12-28 强调的重中之重，参考手绘图 1→2→3 三笔箭头形笔画）</b>：
 *    以目标为中心画一个略扁、略旋转的较小三角形（{@link #TRI_RADIUS}=26px，用户要求三角形必须包住第二段交叉刀光），三条边按顺序（0→1、1→2、2→0）用 {@link TriEdge}
 *    画成三笔<b>白色箭头形斜划</b>（signal_red_tri_edge.png 64×14：白色渐尖笔画 + 末端箭头）：
 *    每条边 {@link #TRI_EDGE_TIME}=0.08s 用 frame 裁剪从起点画到终点，延迟 0/
 *    {@link #TRI_EDGE_DELAY}=0.10/0.20s，头部有白色亮点 {@link EdgeHead} 跟随；<b>每一笔画完只保持
 *    {@link #TRI_HOLD}=0.05s 就 {@link #TRI_FADE}=0.14s 淡出</b>——第一笔在第二/三笔出现时已消失，
 *    所以三角形不是完整闭合的，只有“画了一笔就消失”的趋势；同时弹出 7 枚白色三角碎片
 *    signal_red_tri_shard.png 向外飞散；
 * 2) 三笔画完后（延迟 {@link #TRI_TOTAL}=0.28s）在目标中心（三角形中间）依次划出<b>三笔交叉白色斩线</b>
 *    （用户参考图 9668da59…png：两条长斜线 \ 与 / + 一条较短横线 — 在中心交叉，左端粗亮、向右逐渐变细变淡）：
 *    {@link SlashLine} 用 signal_red_slash_line.png 64×12 白色渐细笔触，每笔 {@link #SLASH_LINE_TIME}=0.07s
 *    画出、延迟 0/0.05/0.10s、保持 {@link #SLASH_LINE_HOLD}=0.10s 后 {@link #SLASH_LINE_FADE}=0.22s 淡出；
 *    同时弹出 7 枚白色小三角碎片（0.04s 起）+ 少量白色/冰白火花 + 一点点红色火花（0.04s 起，约 20% 红）。
 *    <b>不再播放旧的多光束/星爆/弧斩那“一堆”</b>（用户 2026-12-28 反馈：三角形对了，中间只要参考图那种交叉斩线）。
 *
 * <p>素材（脚本 D:\temp\luna-art\make_red_slash_fx.py，全部在 android/src/main/assets/）：
 * <ul>
 *   <li>火花：30 颗 "spark_white.png" 染色（白 25% / 淡粉 0xFFD0D8 15% / 猩红 0xFF3B4E 35% /
 *       暗红 0xD0142E 15% / 深红 0x8E0A18 10%），0~0.55s 延迟，从中心向外喷。</li>
 * </ul>
 *
 * <p>攻击范围（用户需求）：<b>以自机为中心的 3 格（不含自机所在格）</b>——{@link #ATTACK_RANGE}=3，
 * 所有存活、可见（heroFOV）、与自机切比雪夫距离 &lt;= 3 的 ENEMY 敌人都算目标（{@link #targetsInRange}）。
 * {@link #show()} 在每个目标敌人处各爆发一份斩击特效；范围内没有敌人时则以自机面向方向前方 20px 为中心
 * 播一份。全部加在 {@code GameScene.weaponLayer}（世界坐标，角色/墙之上）；伤害/击飞见 {@code RedOrbAttack}。
 * 改法同 SignalSlashFx：时长/大小/淡出改 TRI_EDGE_TIME/TRI_EDGE_DELAY/TRI_HOLD/TRI_FADE，形状改素材脚本；
 * {@link #pickTarget}（带 maxDist）仍供黄球瞬身选目标用（黄球范围 5 格，见 YellowOrbDash.ATTACK_RANGE）。
 */
public class SignalRedSlashFx {

    /** 整体特效参考时长（秒）：三角与刀光同时（最晚约 0.10+0.07+0.10+0.22=0.49s）；带火花约 0.9s 结束。 */
    public static final float DURATION = 0.9f;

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
    private static final float TRI_RADIUS = 34f;   // 用户 2026-12-28：红球特效整体再放大点——26 → 34px（刀光/碎片/火花同步等比放大，仍包在三角形内）

    // ---- 中间三笔交叉白色斩线（用户参考图：两条长斜线 \ 和 / + 一条较短横线 —，在中心交叉）----
    /** 每笔斩线“画”出来的时长（秒）。 */
    public static final float SLASH_LINE_TIME = 0.07f;
    /** 相邻两笔的启动间隔（秒）：三笔依次在 0 / 0.05 / 0.10s 出现（与画三角同时进行）。 */
    public static final float SLASH_LINE_DELAY = 0.05f;
    /** 每笔画完后保持的时长（秒），随后 SLASH_LINE_FADE 内淡出。 */
    public static final float SLASH_LINE_HOLD = 0.10f;
    /** 每笔淡出时长（秒）。 */
    public static final float SLASH_LINE_FADE = 0.22f;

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
     * 先“画三角”（三笔依次露出 + 头部亮点 + 淡出 + 白色三角碎片），三笔画完后只补少量白/红火花；
     * 不再播放旧的多光束/星爆/弧斩（用户 2026-12-28 反馈：中间那一堆不要）。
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
            float sp = Random.Float(58f, 140f);
            layer.add(new Shard(tx + Random.Float(-9f, 9f), ty + Random.Float(-7f, 7f),
                    (float) Math.cos(a) * sp, (float) Math.sin(a) * sp - 10f,
                    Random.Float(0f, 360f), Random.Float(30f, 90f),
                    Random.Float(0.30f, 0.50f), 0.04f + Random.Float(0f, 0.06f)));
        }
        // 中间三笔交叉白色斩线（参考图：\ 长斜线、/ 长斜线、— 短横线，在中心交叉；左端粗亮→右端细淡）
        // 位置相对目标中心 (tx,ty)
        // 用户 2026-12-28 反馈：后面的刀光“小一点、再小一点、细一些”，且三角形要包住第二段特效：
        // 刀光端点全部收在三角形（TRI_RADIUS=26，纵向 ×0.8）内：斜线 (±6, ±8.5)，短横线 x -7.5..6.5。
        float[][] lines = {
                // x1, y1, x2, y2 (相对 tx,ty)                    角度约 -55°（左上→右下）
                {-8f, -11.3f, 8f, 11.3f},
                {8f, -11.3f, -8f, 11.3f},     // 右上→左下（/）
                {-10f, 0.3f, 8.6f, -2.9f},    // 左→右微上斜短横线（—）
        };
        // 用户 2026-12-28：前面（画三角）和后面（交叉刀光）同时进行——刀光延迟不再加 TRI_TOTAL，
        // 从点击后 0 / 0.05 / 0.10s 就与三角笔画一起出现。
        for (int i = 0; i < lines.length; i++) {
            float[] l = lines[i];
            layer.add(new SlashLine(tx + l[0], ty + l[1], tx + l[2], ty + l[3],
                    i * SLASH_LINE_DELAY));
        }
        // 三角画完 → 只补少量火花（白色/冰白为主 + 一点点红色；不再播旧的多光束/星爆/弧斩）
        int[] cols = {0xFFFFFF, 0xE6EEFF, 0xE63B4E, 0xC4141C};
        float[] weights = {0.50f, 0.30f, 0.12f, 0.08f};
        int count = 14;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float sp = Random.Float(34f, 100f);
            float delay = Random.Float(0.04f, 0.28f);   // 与三角/刀光同时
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
            layer.add(new Spark(tx + Random.Float(-7f, 7f), ty + Random.Float(-7f, 7f),
                    vx, vy, Random.Float(0.22f, 0.45f), delay, col));
        }
    }

    /** 在世界坐标 (tx,ty) 处播一份画三角特效（保留接口）。 */
    public static void showAtWorld(float tx, float ty) {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        Group layer = GameScene.weaponLayer != null ? GameScene.weaponLayer : Dungeon.hero.sprite.parent;
        if (layer == null) return;
        spawnTriangleThenSlash(layer, tx, ty);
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
     * 中间三笔交叉白色斩线（用户参考图）：signal_red_slash_line.png 64×12，左端粗亮、右端渐细渐淡。
     * 与 TriEdge 相同的裁剪方式：frame(RectF) 从左到右逐段露出（左端 = 起点），
     * 每条线 SLASH_LINE_TIME 内画出、保持 SLASH_LINE_HOLD 后 SLASH_LINE_FADE 内淡出。
     */
    private static class SlashLine extends Image {
        private final float texW, texH;
        private float delay, life = 0f;
        private boolean fullyDrawn = false;

        SlashLine(float x1, float y1, float x2, float y2, float delay) {
            super("signal_red_slash_line.png");
            this.delay = delay;
            this.texW = width;
            this.texH = height;
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.hypot(dx, dy);
            origin.set(0f, texH / 2f);
            angle = (float) Math.toDegrees(Math.atan2(dy, dx));
            scale.set(len / texW, 0.78f);
            x = x1;
            y = y1 - origin.y;
            alpha(0.8f);
            setReveal(0.001f);
        }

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
            if (life < SLASH_LINE_TIME) {
                setReveal(life / SLASH_LINE_TIME);
                alpha(1f);
                return;
            }
            if (!fullyDrawn) {
                fullyDrawn = true;
                setReveal(1f);
            }
            float after = life - SLASH_LINE_TIME;
            if (after < SLASH_LINE_HOLD) {
                alpha(1f);
            } else {
                float f = (after - SLASH_LINE_HOLD) / SLASH_LINE_FADE;
                if (f >= 1f) {
                    killAndErase();
                    return;
                }
                alpha(1f - f);
            }
        }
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
            scale.set(len / texW, 0.85f);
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
            scale.set(2.8f, 2.8f);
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
            scale.set(0.85f);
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
            float s = 0.85f * (1f - 0.4f * p);
            scale.set(s);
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
