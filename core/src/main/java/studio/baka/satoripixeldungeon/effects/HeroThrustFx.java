package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 拉弥亚（ROGUE）长矛突刺相关的特效，分“攻击动作”与“命中反馈”两类：
 *  - {@link #ghost}：突刺时的冰蓝残影（攻击动作，每次攻击都播放，由 HeroWeapon.thrustFx 调用）；
 *  - {@link #streak}：V 型空气楔子 thrust_streak.png（54×19，攻击动作，每次攻击都播放）；
 *  - {@link #impact}：血色溅射 thrust_impact.png（32×32）+ 14 颗血滴粒子 —— 命中反馈，
 *    只在命中成功后调用：近战由 {@code HeroSprite.onAttackHit}（ROGUE 分支）触发；
 *    罗兰的远程枪命中（法杖/投掷）也复用本方法（{@code HeroSprite.onGunHit}）。
 * 所有特效都加到 GameScene.weaponLayer（位于墙/角色之上）。素材脚本：make_thrust_fx.py。
 */
public class HeroThrustFx {

    private static void add(CharSprite target, Image img) {
        if (GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(img);
        } else if (target != null && target.parent != null) {
            target.parent.addToFront(img);
        }
    }

    /** Afterimage copy of the spear at its current pose, shifted slightly behind the real weapon. */
    public static void ghost(final CharSprite target, final HeroWeapon src, final float offX, final float offY) {
        Image g = new Image(src.texture) {
            private static final float MAX_LIFE = 0.15f;
            private float life = 0f;

            {
                flipHorizontal = src.flipHorizontal;
                flipVertical = src.flipVertical;
                frame(frame());
                scale.set(src.scale);
                origin.set(src.origin);
                angle = src.angle;
                x = src.x + offX;
                y = src.y + offY;
                tint(0xC4F0FF, 0.85f);   // bright icy-blue silhouette
                alpha(0.62f);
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
                alpha(0.62f * (1f - k) * (1f - k));
            }
        };
        add(target, g);
    }

    /** Fast cyan speed line starting near the spear tip and shooting forward along the thrust direction. */
    public static void streak(final CharSprite target, final float anchorX, final float anchorY, final float screenDeg) {
        // V-shaped air-split wedge (apex at the right edge of the texture, local (width-2, height/2)):
        // its apex sits just ahead of the spear tip and stabs forward along the thrust direction.
        Image s = new Image("thrust_streak.png") {
            private static final float MAX_LIFE = 0.20f;
            private float life = 0f;
            private final float rad = (float) Math.toRadians(screenDeg);

            {
                origin.set(width - 2f, height / 2f);
                angle = screenDeg;
                x = anchorX - origin.x;
                y = anchorY - origin.y;
                scale.set(1f);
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
                // stab forward fast, stay pixel-crisp (normal blending, 1:1 scale)
                float speed = 120f * (1f - 0.45f * k);
                x += (float) Math.cos(rad) * speed * Game.elapsed;
                y += (float) Math.sin(rad) * speed * Game.elapsed;
                alpha(k < 0.55f ? 1f : (1f - k) / 0.45f);
            }
        };
        add(target, s);
    }

    /** Blood splatter at the target tile: crisp crimson wound + flying blood droplets. */
    public static void impact(final CharSprite target, final float cx, final float cy) {
        // crisp pixel splatter held briefly, then fading (no rotation / soft scaling so it stays sharp)
        Image im = new Image("thrust_impact.png") {
            private static final float MAX_LIFE = 0.30f;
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
                // stay fully opaque for the first 45% of the effect, then fade out
                alpha(k < 0.45f ? 1f : 1f - (k - 0.45f) / 0.55f);
            }
        };
        add(target, im);

        // flying blood droplets bursting outward from the wound
        int[] colors = {0xF02C2C, 0xD01820, 0xC4141C, 0x9A0C16, 0x8E0A14};
        int count = 14;
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f));
            float speed = Random.Float(35f, 95f);
            float vx = (float) Math.cos(ang) * speed;
            float vy = (float) Math.sin(ang) * speed - 12f; // slight upward arc
            float life = Random.Float(0.20f, 0.36f);
            int color = colors[Random.Int(colors.length)];
            HeroTipSpark drop = new HeroTipSpark(cx + Random.Float(-3f, 3f), cy - 1f + Random.Float(-3f, 3f),
                    vx, vy, life, color);
            add(target, drop);
        }
    }
}
