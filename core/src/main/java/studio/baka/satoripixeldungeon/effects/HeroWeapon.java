package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.CharSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;

/**
 * Weapon that only appears while the hero attacks. It is rotated around the
 * hand position to follow the swing of the attack animation, then removed.
 * The texture points to the right (hilt on the left at GRIP_X/GRIP_Y).
 * During the swing phase small white sparks are emitted at the blade tip to
 * trace the tip's path.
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
    // Roland's gun-blade uses its own crossed silver slash hit flash instead of Alpha's crimson slash
    private final boolean mageBlade;
    // thrust direction as a right-facing screen angle: 0 = right, -45 = up-right, +45 = down-right,
    // -135 = up-left, +135 = down-left (computed from hero -> target cell in HeroSprite)
    private final float thrustDeg;
    // swing-arc aim offset for melee swings (right-facing screen degrees: 0 right, -45 up-right,
    // -90 up, +45 down-right, +90 down, etc.), so the blade swings toward the target direction
    private final float aimDeg;
    // target tile centre for the thrust impact flash (-1 cell = no flash)
    private final float impactX, impactY;
    // screen-space attack direction used to pick the crescent slash frame (0 right, clockwise)
    private float slashScreenDeg;
    private boolean streakSpawned, ghost1Spawned, ghost2Spawned, ghost3Spawned, impactSpawned;
    private float time;
    private float tipX, tipY;
    private float lastTipX, lastTipY;
    private boolean hasLastTip;

    public HeroWeapon(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                      float[] handPath, int style, float drawScale, float thrustDeg) {
        this(target, texture, gripX, gripY, tipLen, handPath, style, drawScale, thrustDeg, -1);
    }

    public HeroWeapon(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                      float[] handPath, int style, float drawScale, float thrustDeg, int thrustCell) {
        this(target, texture, gripX, gripY, tipLen, handPath, style, drawScale, thrustDeg, thrustCell, 0f);
    }

    public HeroWeapon(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                      float[] handPath, int style, float drawScale, float thrustDeg, int thrustCell, float aimDeg) {
        super(texture);
        this.target = target;
        this.tipLen = tipLen;
        this.handPath = handPath;
        this.style = style;
        this.thrustDeg = thrustDeg;
        this.aimDeg = aimDeg;
        if (thrustCell >= 0 && Dungeon.level != null) {
            PointF ip = DungeonTilemap.tileCenterToWorld(thrustCell);
            impactX = ip.x;
            impactY = ip.y;
        } else {
            impactX = impactY = 0f;
        }
        if (drawScale != 1f) scale.set(drawScale);
        dir = target.facingLeft() ? -1f : 1f;
        slashScreenDeg = dir > 0 ? aimDeg : 180f - aimDeg;
        verticalEdgeFlip = !texture.equals("weapon_warrior.png");
        mageBlade = texture.equals("weapon_mage.png");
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

    // spear thrust VFX: speed line + icy afterimages + tip sparks + impact flash at the target tile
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
        // impact star at the target tile when the thrust reaches full reach
        if (!impactSpawned && p >= 0.42f && (impactX != 0f || impactY != 0f)) {
            impactSpawned = true;
            HeroThrustFx.impact(target, impactX, impactY - 2f);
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
        if (style == STYLE_RECOIL) {
            // gun shot hit feedback: blood splatter at the target tile when the shot lands on an enemy
            if (!impactSpawned && p >= 0.14f && (impactX != 0f || impactY != 0f)) {
                impactSpawned = true;
                HeroThrustFx.impact(target, impactX, impactY - 2f);
            }
            return;
        }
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
        // melee slash hit feedback at the target tile around the strike frame
        if (!impactSpawned && p >= 0.46f && (impactX != 0f || impactY != 0f)) {
            impactSpawned = true;
            if (mageBlade) {
                HeroSlashFx.impactBlunt(target, impactX, impactY - 2f);
            } else {
                // Alpha: crossed silver-white double slash with crimson core
                HeroSlashFx.impactCross(target, impactX, impactY - 2f, slashScreenDeg);
            }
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
     * Directed melee swing: the swing arc is rotated by aimDeg (right-facing screen degrees:
     * 0 right, -45 up-right, -90 up, +45 down-right, +90 down; left directions use the mirrored
     * equivalent angle) and a slash hit flash is spawned at targetCell.
     */
    public static void showDirected(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                    float aimDeg, int targetCell) {
        showDirected(target, texture, gripX, gripY, tipLen, null, aimDeg, targetCell);
    }

    public static void showDirected(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                    float[] handPath, float aimDeg, int targetCell) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, handPath, STYLE_SWING, 1f, 0f, targetCell, aimDeg);
        attach(target, w, false);
    }

    public static void showGun(CharSprite target, String texture, float gripX, float gripY, float tipLen) {
        showGun(target, texture, gripX, gripY, tipLen, 0f, -1);
    }

    /** Directed gun shot: aims at aimDeg (8-way right-facing equivalent) and spawns a hit flash at targetCell. */
    public static void showGun(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                               float aimDeg, int targetCell) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, null, STYLE_RECOIL, 1f, 0f, targetCell, aimDeg);
        attach(target, w, false);
    }

    public static void showThrust(CharSprite target, String texture, float gripX, float gripY, float tipLen,
                                  float drawScale, float thrustDeg, int cell) {
        if (target == null || target.parent == null) return;
        HeroWeapon w = new HeroWeapon(target, texture, gripX, gripY, tipLen, null, STYLE_THRUST, drawScale, thrustDeg, cell);
        attach(target, w, true);
    }
}
