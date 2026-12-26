package studio.baka.satoripixeldungeon.sprites;

import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.effects.HeroRing;
import studio.baka.satoripixeldungeon.effects.HeroRingFx;
import studio.baka.satoripixeldungeon.effects.HeroSlashFx;
import studio.baka.satoripixeldungeon.effects.HeroThrustFx;
import studio.baka.satoripixeldungeon.effects.HeroWeapon;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

public class HeroSprite extends CharSprite {

    private static final int FRAME_WIDTH = 36;
    private static final int FRAME_HEIGHT = 36;

    private static final int RUN_FRAMERATE = 20;

    // drawn smaller than the 36px frame so the hero is not oversized next to tiles/mobs
    private static final float HERO_SCALE = 0.75f;

    private static TextureFilm tiers;

    private Animation fly;
    private Animation read;

    private Image heroShadow;
    private boolean mageFacingLeft;
    private boolean mageTextureInit;

    public HeroSprite() {
        super();

        texture(Dungeon.hero.heroClass.spritesheet());
        updateArmor();

        scale.set(HERO_SCALE);

        link(Dungeon.hero);

        // link() re-enables the default squashed-silhouette shadow; use the ellipse shadow below instead
        renderShadow = false;

        if (ch.isAlive())
            idle();
        else
            die();
    }

    @Override
    public PointF center() {
        return new PointF(x + width() / 2f, y + height() / 2f);
    }

    private void updateHeroShadow() {
        if (parent == null) return;
        if (heroShadow == null || (GameScene.shadowLayer != null ? heroShadow.parent != GameScene.shadowLayer : heroShadow.parent != parent)) {
            heroShadow = new Image("hero_shadow.png");
            // shadowLayer only holds the shadow: Group.addToBack fails on an empty group, so use add()
            if (GameScene.shadowLayer != null) {
                GameScene.shadowLayer.add(heroShadow);
            } else {
                parent.addToBack(heroShadow);
            }
        }
        heroShadow.visible = visible;
        heroShadow.x = x + (width() - heroShadow.width()) / 2f;
        heroShadow.y = y + height() - heroShadow.height() + 2f;
    }

    @Override
    public void kill() {
        if (heroShadow != null) {
            heroShadow.killAndErase();
            heroShadow = null;
        }
        super.kill();
    }

    public void updateArmor() {

        TextureFilm film = new TextureFilm(tiers(), Dungeon.hero.tier(), FRAME_WIDTH, FRAME_HEIGHT);

        idle = new Animation(4, true);
        // breathing loop: the whole body floats 1px, arms stay fixed relative to the torso;
        // blink (frames 1/24, eyes closed) once per 6s loop
        idle.frames(film, 21, 21, 22, 22, 21, 21, 23, 23, 21, 21, 22, 22, 21, 21, 1, 24, 21, 21, 23, 23, 21, 21, 22, 22);

        run = new Animation(RUN_FRAMERATE, true);
        run.frames(film, 2, 3, 4, 5, 6, 7);

        die = new Animation(20, false);
        die.frames(film, 8, 9, 10, 11, 12, 11);

        attack = new Animation(15, false);
        attack.frames(film, 13, 14, 15, 25, 0);

        // ranged shot: arm holds the gun forward (26), recoils (27), settles back and returns to idle
        zap = new Animation(15, false);
        zap.frames(film, 26, 27, 27, 26, 0);

        operate = new Animation(8, false);
        operate.frames(film, 16, 17, 16, 17);

        fly = new Animation(1, true);
        fly.frames(film, 18);

        read = new Animation(20, false);
        read.frames(film, 19, 20, 20, 20, 20, 20, 20, 20, 20, 19);

        if (Dungeon.hero.isAlive())
            idle();
        else
            die();
    }

    @Override
    public void place(int p) {
        super.place(p);
        Camera.main.panTo(center(), 5f);
    }

    @Override
    public void move(int from, int to) {
        super.move(from, to);
        if (ch.flying) {
            play(fly);
        }
        Camera.main.panFollow(this, 20f);
    }

    private boolean isMage() {
        return Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.MAGE;
    }

    @Override
    public boolean facingLeft() {
        return isMage() ? mageFacingLeft : flipHorizontal;
    }

    @Override
    public void turnTo(int from, int to) {
        if (!isMage()) {
            super.turnTo(from, to);
            return;
        }
        int fx = from % Dungeon.level.width();
        int tx = to % Dungeon.level.width();
        boolean left = mageFacingLeft;
        if (tx > fx) left = false;
        else if (tx < fx) left = true;
        if (!mageTextureInit || left != mageFacingLeft) {
            mageFacingLeft = left;
            mageTextureInit = true;
            texture(left ? "mage_left.png" : "mage.png");
            flipHorizontal = false;
            if (curAnim != null) frame(curAnim.frames[curFrame]);
        } else {
            flipHorizontal = false;
        }
    }

    @Override
    public void jump(int from, int to, Callback callback) {
        super.jump(from, to, callback);
        play(fly);
    }

    @Override
    public void attack(int cell) {
        super.attack(cell);
        showWeapon(cell);
    }

    @Override
    public void attack(int cell, Callback callback) {
        super.attack(cell, callback);
        showWeapon(cell);
    }

    // mage attack hand path {p, offX, offY}: windup high -> swing forward/up -> follow through low -> rest
    private static final float[] MAGE_HAND_PATH = {
            0.00f, 7.9f, -3.0f,
            0.20f, 7.9f, -3.0f,
            0.40f, 10.1f, -1.5f,
            0.60f, 10.1f, 5.25f,
            0.80f, 6.75f, 8.25f,
            1.00f, 5.25f, 8.25f,
    };

    @Override
    public void zap(int cell) {
        super.zap(cell);
        showGun(cell);
    }

    @Override
    public void zap(int cell, int mode) {
        super.zap(cell, mode);
        showGun(cell);
    }

    @Override
    public void onComplete(MovieClip.Animation anim) {
        // zap has no dedicated completion hook in CharSprite: return to the breathing idle loop
        if (anim == zap && animCallback == null) {
            idle();
            return;
        }
        super.onComplete(anim);
    }

    private void showGun(int cell) {
        if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            // 8-way aimed gun shot; the blood hit flash is spawned later only if the shot actually hits
            HeroWeapon.showGun(this, "weapon_mage_gun.png", 5f, 9f, 40f, attackDirection(cell), -1);
        }
    }

    /** Melee attack landed: spawn the class-specific hit feedback at the enemy's tile. */
    public void onAttackHit(Char enemy) {
        if (enemy == null || Dungeon.level == null || Dungeon.hero == null) return;
        PointF tc = DungeonTilemap.tileCenterToWorld(enemy.pos);
        float aim = attackDirection(enemy.pos);
        float screenDeg = enemy.pos % Dungeon.level.width() < Dungeon.hero.pos % Dungeon.level.width()
                ? 180f - aim : aim;
        if (Dungeon.hero.heroClass == HeroClass.WARRIOR) {
            HeroSlashFx.impactCross(this, tc.x, tc.y - 2f, screenDeg);
        } else if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            HeroSlashFx.impactBlunt(this, tc.x, tc.y - 2f);
        } else if (Dungeon.hero.heroClass == HeroClass.ROGUE) {
            HeroThrustFx.impact(this, tc.x, tc.y - 2f);
        } else if (Dungeon.hero.heroClass == HeroClass.HUNTRESS) {
            HeroRingFx.impact(this, tc.x, tc.y - 6f);
        }
    }

    /** MAGE gun shot landed on an enemy (wand damage / thrown weapon hit): blood splash on its tile. */
    public void onGunHit(Char enemy) {
        if (enemy == null || Dungeon.level == null || Dungeon.hero == null) return;
        PointF tc = DungeonTilemap.tileCenterToWorld(enemy.pos);
        HeroThrustFx.impact(this, tc.x, tc.y - 2f);
    }

    private float attackDirection(int cell) {
        // direction from the hero to the target cell, as a right-facing equivalent screen angle:
        // 0 right, 180 left, -90 up, 90 down, -45 up-right, 45 down-right, -45 up-left, 45 down-left.
        // For left-hemisphere targets HeroWeapon mirrors the motion (handled there via dir < 0).
        if (Dungeon.level == null || Dungeon.hero == null) return 0f;
        int w = Dungeon.level.width();
        int fx = Dungeon.hero.pos % w, fy = Dungeon.hero.pos / w;
        int tx = cell % w, ty = cell / w;
        int dx = Integer.signum(tx - fx), dy = Integer.signum(ty - fy);
        if (dx == 0) return dy < 0 ? -90f : (dy > 0 ? 90f : 0f); // straight up / straight down
        float deg = (float) Math.toDegrees(Math.atan2(dy, dx));
        if (dx > 0) return deg; // right or right diagonal
        float a = 180f - deg;   // left hemisphere: mirror to the equivalent right-facing angle
        if (a > 180f) a -= 360f;
        return a;
    }

    private void showWeapon(int cell) {
        // attack animation only; hit feedback is spawned from onAttackHit() once the hit roll succeeds
        // (so an evaded attack shows no impact effect)
        if (Dungeon.hero.heroClass == HeroClass.WARRIOR) {
            // Alpha's red sword: 8-way directed slash arc
            HeroWeapon.showDirected(this, "weapon_warrior.png", 6.5f, 2.5f, 21.5f, attackDirection(cell), -1);
        } else if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            // Roland's gun-blade: 8-way directed slash arc
            HeroWeapon.showDirected(this, "weapon_mage.png", 15.5f, 5.5f, 31f, MAGE_HAND_PATH,
                    attackDirection(cell), -1);
        } else if (Dungeon.hero.heroClass == HeroClass.ROGUE) {
            // spear artwork from the user's picture, pre-scaled to 100x13 and drawn at 0.7 (~70px long)
            // (runtime minification of the 1622x203 source made the weapon vanish due to sparse sampling)
            // grip further along the shaft so the spear sits well back and looks shorter in reach
            HeroWeapon.showThrust(this, "weapon_rogue.png", 38f, 9f, 43f, 0.7f, attackDirection(cell), -1);
        } else if (Dungeon.hero.heroClass == HeroClass.HUNTRESS) {
            // spiked ring weapon: spins at the target tile instead of being held in hand
            HeroRing.show(this, cell);
        }
    }

    public void read() {
        animCallback = () -> {
            idle();
            ch.onOperateComplete();
        };
        play(read);
    }

    @Override
    public void bloodBurstA(PointF from, int damage) {
        //Does nothing.

        /*
         * This is both for visual clarity, and also for content ratings regarding violence
         * towards human characters. The heroes are the only human or human-like characters which
         * participate in combat, so removing all blood associated with them is a simple way to
         * reduce the violence rating of the game.
         */
    }

    @Override
    public void update() {
        sleeping = ch.isAlive() && ((Hero) ch).resting;

        super.update();

        updateHeroShadow();
    }

    public void sprint(float speed) {
        run.delay = 1f / speed / RUN_FRAMERATE;
    }

    public static TextureFilm tiers() {
        if (tiers == null) {
            SmartTexture texture = TextureCache.get(Assets.ROGUE);
            tiers = new TextureFilm(texture, texture.width, FRAME_HEIGHT);
        }

        return tiers;
    }

    public static Image avatar(HeroClass cl, int armorTier) {

        RectF patch = tiers().get(armorTier);
        Image avatar = new Image(cl.spritesheet());
        RectF frame = avatar.texture.uvRect(0, 0, FRAME_WIDTH, FRAME_HEIGHT);
        frame.shift(patch.left, patch.top);
        avatar.frame(frame);
        avatar.scale.set(0.5f);

        return avatar;
    }
}
