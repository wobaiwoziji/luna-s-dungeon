package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;

/**
 * 英雄攻击时“手上武器”的动画（近战挥砍 / 枪后坐力 / 长矛突刺），用完即销毁。
 *
 * <p>【设计总览 / 改这里之前先看】
 * <ul>
 *   <li>本类<b>只负责攻击动作</b>（武器本体轨迹 + 刀尖/枪口火花/残影），<b>不负责命中反馈</b>。
 *       命中/受击特效统一由 {@code HeroSprite.onAttackHit}/{@code onGunHit} 在命中判定成功后生成，
 *       所以敌人闪避时这里不会有任何受击特效（不要在这里按“目标格有敌人”生成命中特效，之前就是这么错的）。</li>
 *   <li>入口：{@code HeroSprite.attack(cell)} → {@code showWeapon(cell)} → 本类 showDirected/showThrust；
 *       远程 {@code HeroSprite.zap(cell)} → {@code showGun(cell)} → 本类 showGun。</li>
 *   <li>三种动作风格 {@link #STYLE_SWING} / {@link #STYLE_RECOIL} / {@link #STYLE_THRUST}，
 *       全部由 {@link #updatePose(float)} 按进度 p（0..1，总时长 {@link #DURATION}=0.33s 与攻击帧同步）计算。</li>
 *   <li>8 方向：{@code aimDeg}/{@code thrustDeg} 是“朝右时为 0°”的屏幕角度（右下为正、右上为负，见
 *       {@code HeroSprite.attackDirection}）；朝左时（dir=-1）由本类镜像/取负角处理。</li>
 *   <li>贴图约定：素材朝右，握把/原点由参数 gripX/gripY 给出，tipLen 是握把到刀尖/枪口/矛尖的长度（像素），
 *       用于刀尖火花和残影定位。素材不是 warrior 时默认启用 verticalEdgeFlip（刀背/刀刃垂直翻转，见构造器）。</li>
 *   <li>改手感：挥砍节奏在 updatePose 的 windup/swing/settle 三段角度（-110→-130→+50→+75）；
 *       枪后坐力 kick=2.2、抬枪 tilt=-12、节奏 0.12/0.78；突刺前刺节奏 0.18/0.46。火花密度看 SPARK_SPACING。</li>
 * </ul>
 */
public class HeroWeapon extends Image {

    private static final float DURATION = 0.33f;

    private static final float SWING_START = 0.20f;
    private static final float SWING_END = 0.52f;
    private static final float SPARK_SPACING = 1.3f;   // px between sparks along the tip path

    private final CharSprite target;
    private final float dir;
    private final float tipLen;
    // optional hand path keyframes {p, offX, offY, ...} in stage pixels relative to the sprite centre;
    // offX is mirrored by facing direction. null keeps the fixed hand offset.
    private final float[] handPath;
    // weapon motion styles: blade swing arc, gun recoil kick, spear forward thrust
    public static final int STYLE_SWING = 0;
    public static final int STYLE_RECOIL = 1;
    public static final int STYLE_THRUST = 2;
    private final int style;
    // true: blade texture needs a vertical edge flip when facing right (mage sword);
    // false: texture is already oriented correctly for the right-facing swing (warrior blade) and
    //        the left-facing swing is a horizontal mirror of it
    private final boolean verticalEdgeFlip;
    // thrust direction as a right-facing screen angle: 0 = right, -45 = up-right, +45 = down-right,
    // -135 = up-left, +135 = down-left (computed from hero -> target cell in HeroSprite)
    private final float thrustDeg;
    // swing-arc / gun aim offset for melee swings (right-facing screen degrees: 0 right, -45 up-right,
    // -90 up, +45 down-right, +90 down, etc.), so the blade/gun points toward the target direction
    private final float aimDeg;
    // one-shot spawn flags for the thrust VFX (speed wedge + 3 afterimages)
    private boolean streakSpawned, ghost1Spawned, ghost2Spawned, ghost3Spawned;
    private float time;
    // current blade-tip / muzzle position and previous sample (for trail sparks)
    private float tipX, tipY;
    private float lastTipX, lastTipY;
    private boolean hasLastTip;

    public HeroWeapon(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                      float[] handPath, int style, float drawScale, float thrustDeg) {
        this(target, texture, gripX, gripY, tipLen, handPath, style, drawScale, thrustDeg, 0f);
    }

    /**
     * @param target   hero sprite the weapon is attached to (pose is computed from target.center())
     * @param handPath optional hand keyframes {p, offX, offY, ...} for STYLE_SWING (Roland's gun-blade); null = fixed hand
     * @param style    STYLE_SWING (blade arc) / STYLE_RECOIL (gun) / STYLE_THRUST (spear)
     * @param thrustDeg STYLE_THRUST direction (right-facing equivalent screen degrees)
     * @param aimDeg    STYLE_SWING / STYLE_RECOIL direction (right-facing equivalent screen degrees)
     */
    public HeroWeapon(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                      float[] handPath, int style, float drawScale, float thrustDeg, float aimDeg) {
        super(texture);
        this.target = target;
        this.tipLen = tipLen;
        this.handPath = handPath;
        this.style = style;
        this.thrustDeg = thrustDeg;
        this.aimDeg = aimDeg;
        if (drawScale != 1f) scale.set(drawScale);
        dir = target.facingLeft() ? -1f : 1f;
        // only Alpha's blade is already oriented for a right-facing swing; all others (mage sword) flip vertically
        verticalEdgeFlip = !texture.equals("weapon_warrior.png");
        if (style == STYLE_RECOIL || style == STYLE_THRUST) {
            // gun points right in its texture: mirror it horizontally when facing left
            if (dir < 0) {
                flipHorizontal = true;
                frame(frame());
                origin.set(width - gripX, gripY);
            } else {
                origin.set(gripX, gripY);
            }
        } else if (verticalEdgeFlip) {
            if (dir > 0) {
                // facing right: flip the blade across its own long axis so the cutting edge leads
                // the swing (the left-facing swing, which rotates the texture by 180-deg, is the reference)
                flipVertical = true;
                frame(frame());
                origin.set(gripX, height - gripY);
            } else {
                origin.set(gripX, gripY);
            }
        } else {
            // warrior blade: the texture is already oriented for a right-facing swing;
            // mirror it horizontally for left-facing so the cutting edge stays identical
            if (dir < 0) {
                flipHorizontal = true;
                frame(frame());
                origin.set(width - gripX, gripY);
            } else {
                origin.set(gripX, gripY);
            }
        }
        time = 0f;
        updatePose(0f);
    }

    private float sampleHand(float p, int col) {
        int n = handPath.length / 3;
        if (n == 0 || p <= handPath[0]) return n == 0 ? 0f : handPath[col];
        for (int i = 1; i < n; i++) {
            float p0 = handPath[(i - 1) * 3];
            float p1 = handPath[i * 3];
            if (p <= p1) {
                float t = (p1 <= p0) ? 1f : (p - p0) / (p1 - p0);
                float v0 = handPath[(i - 1) * 3 + col];
                float v1 = handPath[i * 3 + col];
                return v0 + (v1 - v0) * t;
            }
        }
        return handPath[(n - 1) * 3 + col];
    }

    private void updatePose(float p) {
        if (target == null) return;
        PointF c = target.center();
        if (style == STYLE_THRUST) {
            // spear thrust: small pullback, fast lunge forward, then recover; spear stays level
            float f;
            if (p < 0.18f) {
                f = -(p / 0.18f) * 0.35f;
            } else if (p < 0.46f) {
                f = -0.35f + ((p - 0.18f) / 0.28f) * 1.35f;
            } else {
                f = 1f - Math.min(1f, (p - 0.46f) / 0.54f);
            }
            float arad = (float) Math.toRadians(thrustDeg);
            float fx = (float) Math.cos(arad);
            float fy = (float) Math.sin(arad);
            float reach = 5f + 8f * f;
            float handX = c.x + dir * fx * reach;
            float handY = c.y + 5.5f + fy * reach;
            x = handX - origin.x;
            y = handY - origin.y;
            angle = dir < 0 ? -thrustDeg : thrustDeg;
            tipX = handX + dir * fx * tipLen;
            tipY = handY + fy * tipLen;
            return;
        }
        if (style == STYLE_RECOIL) {
            // quick kick back + muzzle rise, then settle; hand offset matches the gun-holding arm frame
            float k;
            if (p < 0.12f) {
                k = p / 0.12f;
            } else if (p < 0.78f) {
                float e = 1f - (p - 0.12f) / 0.66f;
                k = e * e;
            } else {
                k = 0f;
            }
            float kick = 2.2f * k;
            float tilt = -12f * k;
            // aim the gun along attackDirection (8-way); muzzle rises by tilt during recoil
            float arad = (float) Math.toRadians(aimDeg);
            float fx = (float) Math.cos(arad), fy = (float) Math.sin(arad);
            // hand offset from sprite centre (aim frame 26); horizontally-facing left uses the
            // mirrored art pixel (x -> 35 - x), which sits 0.5 frame px further out
            float reach = 9.375f - kick + (aimDeg == 0f && dir < 0 ? 0.75f : 0f);
            float handX = c.x + dir * fx * reach;
            float handY = c.y + 2.25f - 0.4f * k + fy * reach;
            x = handX - origin.x;
            y = handY - origin.y;
            float totalDeg = aimDeg + tilt;   // right-facing equivalent angle incl. muzzle rise
            angle = dir < 0 ? -totalDeg : totalDeg;
            float rad = (float) Math.toRadians(totalDeg);
            tipX = handX + dir * (float) Math.cos(rad) * tipLen;
            tipY = handY + (float) Math.sin(rad) * tipLen;
            return;
        }
        float handX, handY;
        if (handPath != null) {
            handX = c.x + dir * sampleHand(p, 1);
            handY = c.y + sampleHand(p, 2);
        } else {
            handX = c.x + dir * 5f;
            handY = c.y + 5.5f;
        }
        x = handX - origin.x;
        y = handY - origin.y;
        // screen degrees: 0 = right, negative = up, positive = down
        float deg;
        if (p < 0.20f) {
            deg = -110f - (p / 0.20f) * 20f;                       // windup: raise back to -130
        } else if (p < 0.52f) {
            deg = -130f + ((p - 0.20f) / 0.32f) * 180f;            // swing: -130 -> +50
        } else {
            deg = 50f + ((p - 0.52f) / 0.48f) * 25f;               // settle: 50 -> 75
        }
        deg += aimDeg;        // rotate the whole swing arc toward the attack direction (8-way)
        float swingDeg = deg; // original right-facing swing angle for tip tracking
        if (dir < 0) {
            // vertical-flip weapons use a 180-deg rotation for left-facing; horizontally
            // mirrored weapons simply negate the rotation angle
            deg = verticalEdgeFlip ? 180f - deg : -deg;
        }
        angle = deg;
        // blade tip position (image rotates around the grip origin)
        float rad = (float) Math.toRadians(swingDeg);
        tipX = handX + dir * (float) Math.cos(rad) * tipLen;
        tipY = handY + (float) Math.sin(rad) * tipLen;
    }

    private void emitAlong(float x0, float y0, float x1, float y1) {
        if (parent == null) return;
        float dx = x1 - x0, dy = y1 - y0;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        int n = Math.max(1, Math.round(dist / SPARK_SPACING));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            float px = x0 + dx * t + Random.Float(-0.6f, 0.6f);
            float py = y0 + dy * t + Random.Float(-0.6f, 0.6f);
            float vx = Random.Float(-5f, 5f);
            float vy = Random.Float(-5f, 5f);
            float life = Random.Float(0.22f, 0.32f);
            parent.add(new HeroTipSpark(px, py, vx, vy, life));
        }
    }

    private void emitThrustSparks(float x0, float y0, float x1, float y1, float dxDir, float dyDir) {
        if (parent == null) return;
        float dx = x1 - x0, dy = y1 - y0;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        int n = Math.max(1, Math.round(dist / 0.9f));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            float px = x0 + dx * t + Random.Float(-0.8f, 0.8f);
            float py = y0 + dy * t + Random.Float(-0.8f, 0.8f);
            // sparks drift back along the thrust axis so the tip leaves a bright icy-blue trail
            float vx = -dxDir * Random.Float(12f, 30f) + Random.Float(-9f, 9f);
            float vy = -dyDir * Random.Float(12f, 30f) + Random.Float(-9f, 9f);
            float life = Random.Float(0.20f, 0.34f);
            int color = Random.Float() < 0.45f ? 0xFFFFFF : 0xD8F4FF;
            parent.add(new HeroTipSpark(px, py, vx, vy, life, color));
        }
    }

    // spear thrust attack VFX (played on every attack, hit or miss): speed wedge + icy afterimages + tip sparks.
    // NOTE: the blood impact itself is NOT here - HeroSprite.onAttackHit -> HeroThrustFx.impact (hit only).
    private void thrustFx(float p) {
        float arad = (float) Math.toRadians(thrustDeg);
        float fx = (float) Math.cos(arad);
        float fy = (float) Math.sin(arad);
        float dxDir = dir * fx, dyDir = fy;
        float screenDeg = dir > 0 ? thrustDeg : 180f - thrustDeg;

        // V-shaped air-split wedge flashes as the lunge starts, apex just ahead of the spear tip
        if (!streakSpawned && p >= 0.16f) {
            streakSpawned = true;
            HeroThrustFx.streak(target, tipX + dxDir * 6f, tipY + dyDir * 6f, screenDeg);
        }
        // afterimages left behind during the lunge
        if (!ghost1Spawned && p >= 0.20f) {
            ghost1Spawned = true;
            HeroThrustFx.ghost(target, this, -dxDir * 4f, -dyDir * 4f);
        }
        if (!ghost2Spawned && p >= 0.28f) {
            ghost2Spawned = true;
            HeroThrustFx.ghost(target, this, -dxDir * 8f, -dyDir * 8f);
        }
        if (!ghost3Spawned && p >= 0.38f) {
            ghost3Spawned = true;
            HeroThrustFx.ghost(target, this, -dxDir * 13f, -dyDir * 13f);
        }
        // icy-blue tip trail during the lunge window
        if (p >= 0.18f && p <= 0.50f) {
            if (!hasLastTip) {
                hasLastTip = true;
                lastTipX = tipX;
                lastTipY = tipY;
                emitThrustSparks(tipX, tipY, tipX, tipY, dxDir, dyDir);
            } else {
                emitThrustSparks(lastTipX, lastTipY, tipX, tipY, dxDir, dyDir);
                lastTipX = tipX;
                lastTipY = tipY;
            }
        } else if (p < 0.18f) {
            hasLastTip = false;
        }
    }

    @Override
    public void update() {
        super.update();
        if (parent == null) return;
        time += Game.elapsed;
        if (time >= DURATION) {
            killAndErase();
            return;
        }
        float p = time / DURATION;
        updatePose(p);
        alpha(p < 0.85f ? 1f : 1f - (p - 0.85f) / 0.15f);
        if (style == STYLE_THRUST) {
            thrustFx(p);
            return;
        }
        if (style == STYLE_RECOIL) return;   // gun: pose only; hit blood comes from HeroSprite.onGunHit
        if (style != STYLE_SWING) return;
        if (p >= SWING_START && p <= SWING_END) {
            if (!hasLastTip) {
                hasLastTip = true;
                lastTipX = tipX;
                lastTipY = tipY;
                emitAlong(tipX, tipY, tipX, tipY);
            } else {
                emitAlong(lastTipX, lastTipY, tipX, tipY);
                lastTipX = tipX;
                lastTipY = tipY;
            }
        } else if (p < SWING_START) {
            hasLastTip = false;
        }
    }

    public static void show(CharSprite target, String texture, float gripX, float gripY, float tipLen) {
        show(target, texture, gripX, gripY, tipLen, null, 1f);
    }

    public static void show(CharSprite target, String texture, float gripX, float gripY, float tipLen, float[] handPath) {
        show(target, texture, gripX, gripY, tipLen, handPath, 1f);
    }

    private static void attach(CharSprite target, HeroWeapon w, boolean topLayer) {
        // topLayer weapons go into GameScene.weaponLayer (above walls) so they may overlap walls
        if (topLayer && GameScene.weaponLayer != null) {
            GameScene.weaponLayer.add(w);
        } else {
            target.parent.addToFront(w);
        }
    }

    public static void show(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                            float[] handPath, float drawScale) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, handPath, STYLE_SWING, drawScale, 0f);
        attach(target, w, false);
    }

    /**
     * 近战挥砍动画（8 方向）：挥砍弧整体按 aimDeg 旋转（朝右等效屏幕角：0 右、-45 右上、-90 上、
     * +45 右下、+90 下；左侧目标由 HeroSprite.attackDirection 镜像成等效右向角）。
     * 只播动作，不生成命中特效；命中特效见 {@code HeroSprite.onAttackHit}。
     */
    public static void showDirected(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                    float aimDeg) {
        showDirected(target, texture, gripX, gripY, tipLen, null, aimDeg);
    }

    public static void showDirected(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                    float[] handPath, float aimDeg) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, handPath, STYLE_SWING, 1f, 0f, aimDeg);
        attach(target, w, false);
    }

    public static void showGun(CharSprite target, String texture, float gripX, float gripY, float tipLen) {
        showGun(target, texture, gripX, gripY, tipLen, 0f);
    }

    /**
     * 远程枪械后坐力动画（8 方向瞄准）：aimDeg 同上（朝右等效屏幕角），开火时枪口沿 aimDeg 方向偏转。
     * 只播动作；命中血溅见 {@code HeroSprite.onGunHit}（法杖伤害 / 投掷命中时触发）。
     */
    public static void showGun(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                               float aimDeg) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, null, STYLE_RECOIL, 1f, 0f, aimDeg);
        attach(target, w, false);
    }

    /** 长矛突刺动画（8 方向）；残影/V 楔子/冰蓝火花是攻击动作本身，命中血溅另由 HeroSprite.onAttackHit 触发。 */
    public static void showThrust(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                  float drawScale, float thrustDeg) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, null, STYLE_THRUST, drawScale, thrustDeg);
        attach(target, w, true);
    }
}
