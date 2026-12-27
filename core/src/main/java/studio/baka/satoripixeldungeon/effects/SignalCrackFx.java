package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 蓝色信号球点击特效（设计：点击蓝球 → 自机周围地面出现裂痕 + 白色粒子，约 1 秒后消失）。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 里点击的球是蓝色（散球/二连组/三连组都触发）时调用
 * {@link #show()}。与 SignalBoost（蓝球强化状态）互相独立：无论是否处于强化，只要点了蓝球就播。
 *
 * <p>组成 / 图层：
 * <ul>
 *   <li>裂痕 {@link Crack}：贴图 {@code signal_crack.png}（64×64 白色/冰蓝放射裂纹 + 暗色描边 +
 *       淡光晕，脚本 D:\temp\luna-art\make_signal_crack.py），加在 {@code GameScene.shadowLayer}
 *       （地面层，位于角色/怪物/墙之下，看起来像背景地面裂开）；以自机脚下（hero.sprite.center() + y 6）
 *       为中心，前 0.12s 从 0.7 倍快速展开到 1.0 倍，中间保持不透明，最后 0.35s 淡出，总时长
 *       {@link #DURATION}=1.0s 后 killAndErase。</li>
 *   <li>白色粒子：{@link HeroTipSpark}（spark_white.png 染色，白/冰蓝 0xCFE8FF），加在
 *       {@code GameScene.weaponLayer}（在角色与墙之上）。开场立刻在周围 10 颗，之后前 0.75s 每 0.05s
 *       在自机周围半径 12~30px 随机位置向上飘 1 颗（life 0.35~0.8s）。</li>
 * </ul>
 *
 * <p>怎么改：时长改 {@link #DURATION}；裂痕贴图改 make_signal_crack.py 重新生成；展开/淡出时间看
 * Crack.update 的 0.12f / 0.35f；粒子数量/范围/速度看 spawnSpark 与 0.05f 发射间隔。
 * 想换图层（例如让裂痕盖在角色上）把 add 的 shadowLayer 改成 weaponLayer 即可。
 */
public class SignalCrackFx {

    /** 裂痕 + 粒子总时长（秒）；用户要求约 1 秒后消失。 */
    public static final float DURATION = 1.0f;

    /** 点击蓝色信号球时调用：在自机周围生成裂痕 + 白色粒子（1 秒后自动消失）。 */
    public static void show() {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
        CharSprite s = Dungeon.hero.sprite;
        PointF c = s.center();
        float cx = c.x;
        float cy = c.y + 6f;   // 略向下 = 自机脚下/地面位置

        Crack crack = new Crack(cx, cy);
        if (GameScene.shadowLayer != null) {
            GameScene.shadowLayer.add(crack);        // 地面层：在角色和墙下面，像背景裂开
        } else if (s.parent != null) {
            s.parent.addToBack(crack);
        }
        // 开场立即在周围撒一圈白色粒子
        for (int i = 0; i < 10; i++) spawnSpark(cx, cy);
    }

    /** 在自机周围半径 12~30px 内生成 1 颗白色/冰蓝粒子，向上微飘。 */
    private static void spawnSpark(float cx, float cy) {
        float ang = Random.Float((float) (Math.PI * 2));
        float r = Random.Float(12f, 30f);
        float px = cx + (float) Math.cos(ang) * r;
        float py = cy + (float) Math.sin(ang) * r * 0.7f;
        float vx = Random.Float(-16f, 16f);
        float vy = Random.Float(-34f, -8f);          // 向上飘
        float life = Random.Float(0.35f, 0.8f);
        int col = Random.Float() < 0.75f ? 0xFFFFFF : 0xCFE8FF;
        HeroTipSpark spark = new HeroTipSpark(px, py, vx, vy, life, col);
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(spark);
        } else if (Dungeon.hero != null && Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null) {
            Dungeon.hero.sprite.parent.addToFront(spark);
        }
    }

    /** 裂痕本体：展开 → 停留 → 淡出，同时前 0.75s 持续发射白色粒子。 */
    private static class Crack extends Image {

        private final float cx, cy;
        private float life = 0f;
        private float emitTimer = 0f;

        Crack(float cx, float cy) {
            super("signal_crack.png");
            this.cx = cx;
            this.cy = cy;
            origin.set(width / 2f, height / 2f);
            x = cx - origin.x;
            y = cy - origin.y;
            alpha(1f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= DURATION) {
                killAndErase();
                return;
            }
            // 前 0.12s 快速展开 0.7 -> 1.0 倍
            float spread = Math.min(1f, life / 0.12f);
            float s = 0.7f + 0.3f * spread;
            scale.set(s);
            // 最后 0.35s 淡出，其余时间 alpha=1
            if (life < DURATION - 0.35f) {
                alpha(1f);
            } else {
                alpha(Math.max(0f, (DURATION - life) / 0.35f));
            }
            // 前 0.75s 每 0.05s 在自机周围持续冒白色粒子（同时开场已有 10 颗）
            if (life < 0.75f) {
                emitTimer -= Game.elapsed;
                while (emitTimer <= 0f) {
                    emitTimer += 0.05f;
                    spawnSpark(cx, cy);
                }
            }
        }
    }
}
