package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 近战“命中反馈”特效集合（只在命中判定成功后由 {@code HeroSprite.onAttackHit} 调用，
 * 敌人闪避时不会触发；所有贴图 1:1 显示、不做运行时旋转/缩放，保持锐利像素）。
 *
 * <p>各方法对应角色与素材（素材生成脚本都在 D:\temp\luna-art\）：
 * <ul>
 *   <li>{@link #impactCross} — 阿尔法（WARRIOR）：slash_hit_mage.png，24×24 8 帧预旋转交叉斩
 *       （银白 X + 猩红核心 + 血迹/血滴），脚本 make_mage_slash_hit.py。</li>
 *   <li>{@link #impactBlunt} — 罗兰（MAGE 近战）：impact_blunt.png，31×31 单帧钝击冲击波+血迹，
 *       脚本 make_blunt_hit.py。</li>
 *   <li>{@link #impact} — 旧版月牙细斩痕（slash_hit.png 24×24 8 帧），当前未被调用，保留备用。</li>
 * </ul>
 * 所有特效都加到 GameScene.weaponLayer（位于墙/角色之上）；没有 weaponLayer 时退化为加到角色父组。
 * 想要新特效：在 HeroSprite.onAttackHit 里调用新方法，贴图放 assets，脚本放 D:\temp\luna-art\。
 */
public class HeroSlashFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

    /** 旧版月牙斩（slash_hit.png，当前未使用，保留备用）。screenDeg 选帧：0=右，顺时针每 45° 一帧。 */
    public static void impact(final CharSprite target, final float cx, final float cy, float screenDeg) {
        // small flat crescent slash strip: 8 pre-rotated 24x24 frames (0 = right, clockwise every 45 degrees)
        int idx = (Math.round(screenDeg / 45f) % 8 + 8) % 8;
        final int frameIdx = idx;
        // crisp pixel crescent slash: held opaque briefly, then quick fade (no runtime rotation / scaling)
        Image im = new Image("slash_hit.png") {
            private static final float MAX_LIFE = 0.22f;
            private float life = 0f;

            {
                frame(frameIdx * 24, 0, 24, 24);
                origin.set(width / 2f, height / 2f);
                x = cx - origin.x;
                y = cy - origin.y;
                alpha(1f);
            }

            @Override
            public void update() {
                super.update();
                life += Game.elapsed;
                if (life >= MAX_LIFE) {
                    killAndErase();
                    return;
                }
                float k = life / MAX_LIFE;
                alpha(k < 0.5f ? 1f : (1f - k) / 0.5f);
            }
        };
        add(target, im);

        // fewer, smaller white-hot and blood-red sparks flicked out from the cut
        int[] colors = {0xFFFFFF, 0xFFE4DC, 0xF03030, 0xD01820, 0x9A0C16};
        int count = 7;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.4f, 0.4f));
            float speed = Random.Float(24f, 68f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.14f, 0.24f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-3f, 3f), cy + Random.Float(-3f, 3f),
                    vx, vy, life, color));
        }
    }

    /**
     * 罗兰（MAGE）近战命中：钝击反馈 —— 冲击波圆弧 + 方头粗十字 + 暖白中心 + 灰白碎块尘埃，
     * 贴图 impact_blunt.png（31×31，已叠加血迹/血丝/血滴），刻意区别于阿尔法的斩击。
     * 命中才调用（HeroSprite.onAttackHit 的 MAGE 分支）。持续时间 MAX_LIFE=0.24s。
     */
    public static void impactBlunt(final CharSprite target, final float cx, final float cy) {
        // crisp pixel shock impact: held opaque briefly, then quick fade (1:1 scale, no rotation)
        Image im = new Image("impact_blunt.png") {
            private static final float MAX_LIFE = 0.24f;
            private float life = 0f;

            {
                origin.set(width / 2f, height / 2f);
                x = cx - origin.x;
                y = cy - origin.y;
                alpha(1f);
            }

            @Override
            public void update() {
                super.update();
                life += Game.elapsed;
                if (life >= MAX_LIFE) {
                    killAndErase();
                    return;
                }
                float k = life / MAX_LIFE;
                alpha(k < 0.5f ? 1f : (1f - k) / 0.5f);
            }
        };
        add(target, im);

        // slow heavy thud particles: grey/silver dust & debris chunks flying outward
        int[] colors = {0xFFFFFF, 0xDCE4EE, 0xB0BECA, 0x7E8A9A, 0x565E6E};
        int count = 9;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.3f, 0.3f));
            float speed = Random.Float(18f, 52f);   // slower than blade sparks -> heavy blunt feel
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.18f, 0.32f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, life, color));
        }
    }

    /**
     * 阿尔法（WARRIOR）命中：银白交叉双斩（X 形）+ 猩红核心 + 血迹溅射，8 方向预旋转帧。
     * 贴图 slash_hit_mage.png（24×24×8 帧，脚本 make_mage_slash_hit.py），叠加：
     *   - 8 颗银白/猩红火花（colors 数组，速度 28~78）
     *   - 5 颗额外暗红血滴（带 +14 向下坠的微弱重力感）
     * screenDeg 选帧：0=右，顺时针每 45° 一帧（左向由调用方镜像）。MAX_LIFE=0.22s。
     */
    /**
     * 阿尔法（红樱）敌人受击反馈（用户 2026-12-28）：在敌人身上闪一个**红色细小的月牙**
     * （slash_hit_red_crescent.png 40×14，亮红芯 + 红色体 + 暗红 glow）。
     * 方向跟随攻击方向：凸面朝攻击方向（angle = screenDeg + 90°，朝右=90° 月牙凸向右、朝左凸向左、朝上凸向上）；
     * 生命 0.24s：0.8→1.15 倍轻微放大并淡出，只加在 weaponLayer（真实命中才调用：Hero.onAttackComplete）。
     */
    public static void impactRedCrescent(final CharSprite target, final float cx, final float cy, float screenDeg) {
        Image im = new Image("slash_hit_red_crescent.png") {
            private static final float MAX_LIFE = 0.24f;
            private float life = 0f;

            {
                origin.set(width / 2f, height / 2f);
                // 月牙贴图凸面朝上 (0,-1)；顺时针再转 90° 让凸面指向攻击方向（用户反馈之前方向不对）
                angle = screenDeg + 90f;
                x = cx - origin.x;
                y = cy - origin.y;
                scale.set(0.8f);
                alpha(1f);
            }

            @Override
            public void update() {
                super.update();
                life += Game.elapsed;
                if (life >= MAX_LIFE) {
                    killAndErase();
                    return;
                }
                float k = life / MAX_LIFE;
                float s = 0.8f + 0.35f * k;
                scale.set(s);
                alpha(k < 0.5f ? 1f : (1f - k) / 0.5f);
            }
        };
        add(target, im);
    }

    public static void impactCross(final CharSprite target, final float cx, final float cy, float screenDeg) {
        int idx = (Math.round(screenDeg / 45f) % 8 + 8) % 8;
        final int frameIdx = idx;
        Image im = new Image("slash_hit_mage.png") {
            private static final float MAX_LIFE = 0.22f;
            private float life = 0f;

            {
                frame(frameIdx * 24, 0, 24, 24);
                origin.set(width / 2f, height / 2f);
                x = cx - origin.x;
                y = cy - origin.y;
                alpha(1f);
            }

            @Override
            public void update() {
                super.update();
                life += Game.elapsed;
                if (life >= MAX_LIFE) {
                    killAndErase();
                    return;
                }
                float k = life / MAX_LIFE;
                alpha(k < 0.5f ? 1f : (1f - k) / 0.5f);
            }
        };
        add(target, im);

        // silver-white and crimson sparks flung from the crossing point
        int[] colors = {0xFFFFFF, 0xE6F2FC, 0xC4DAEC, 0xF03038, 0xE0262C, 0xC4141C, 0x9A0C16};
        int count = 8;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float speed = Random.Float(28f, 78f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed;
            float life = Random.Float(0.14f, 0.26f);
            int color = colors[Random.Int(colors.length)];
            add(target, new HeroTipSpark(cx + Random.Float(-3f, 3f), cy + Random.Float(-3f, 3f),
                    vx, vy, life, color));
        }
        // extra crimson blood droplets flung off the cut with a little downward pull
        int[] blood = {0xF03038, 0xE0262C, 0xC4141C, 0x9A0C16, 0x7E0A12};
        for (int i = 0; i < 5; i++) {
            float ang = (float) (Math.PI * 2 * i / 5 + Random.Float(-0.5f, 0.5f));
            float speed = Random.Float(34f, 82f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed + 14f;
            float life = Random.Float(0.18f, 0.30f);
            add(target, new HeroTipSpark(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                    vx, vy, life, blood[Random.Int(blood.length)]));
        }
    }
}
