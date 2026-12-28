package studio.baka.satoripixeldungeon.sprites;

import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.items.weapon.WornShortsword;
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

    /*
     * 攻击流程总览（改攻击 / 命中反馈先看这里）：
     *  1) 玩家发起近战：Hero.actAttack -> sprite.attack(cell) -> 这里播放攻击帧并调用 showWeapon(cell)，
     *     只生成“武器挥动/突刺/环刃旋转”的攻击动画；
     *  2) 攻击帧播完：CharSprite.onComplete(attack) -> Hero.onAttackComplete() -> Hero.attack(enemy) 做命中判定；
     *  3) 只有命中判定成功（hit == true）才调用 onAttackHit(enemy) 生成受击特效；敌人闪避时什么都不生成。
     * 因此新增角色受击特效时，请在 onAttackHit(enemy) 里加分支，不要在 showWeapon 里按目标格判断。
     */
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

    /*
     * 远程/投掷流程：法杖 Wand.zap 与投掷 Item.cast 都会调用 sprite.zap(cell)。
     * showGun 只播 Roland 的 8 方向枪械后坐力动画；枪口血溅命中特效在真正造成伤害/命中时才触发：
     *   - 法杖：Char.damage(dmg, src instanceof Wand) -> HeroSprite.onGunHit
     *   - 投掷：Hero.shoot(enemy, wep) 命中 -> HeroSprite.onGunHit
     */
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

    /** Roland's ranged gun recoil animation, aimed 8-way along the target direction. */
    private void showGun(int cell) {
        if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            // weapon_mage_gun.png 46x12：grip(5,9)，枪口 tipLen=40；命中血溅不在动画里生成
            HeroWeapon.showGun(this, "weapon_mage_gun.png", 5f, 9f, 40f, attackDirection(cell));
        }
    }

    /**
     * 近战命中成功时调用（由 Hero.onAttackComplete 在 attack(enemy)==true 后触发），在敌人所在格
     * 生成该角色的受击反馈。敌人闪避（attack 返回 false）时不会调用，所以闪避不触发受击特效。
     * 各角色对应特效（贴图 + 生成脚本见 docs/LUNA_MOD_DESIGN.md）：
     *   WARRIOR 阿尔法 -> HeroSlashFx.impactCross  （slash_hit_mage.png，银白交叉斩 + 血滴）
     *   MAGE    罗兰   -> HeroSlashFx.impactBlunt   （impact_blunt.png，钝击冲击波 + 血迹）
     *   ROGUE   拉弥亚 -> HeroThrustFx.impact       （thrust_impact.png，血色溅射 + 血滴粒子）
     *   HUNTRESS 露娜  -> HeroRingFx.impact         （impact_ring.png，4 帧向内切割螺旋）
     * 新增角色：在这里加一个 else if 分支即可；特效实现建议放在对应 Fx 类里（统一加到 weaponLayer）。
     */
    public void onAttackHit(Char enemy) {
        if (enemy == null || Dungeon.level == null || Dungeon.hero == null) return;
        PointF tc = DungeonTilemap.tileCenterToWorld(enemy.pos);
        float aim = attackDirection(enemy.pos);
        // 屏幕角度：朝左的目标镜像 180-aim，用来选 8 方向斩击帧（帧 0=右，顺时针每 45° 一帧）
        float screenDeg = enemy.pos % Dungeon.level.width() < Dungeon.hero.pos % Dungeon.level.width()
                ? 180f - aim : aim;
        if (Dungeon.hero.heroClass == HeroClass.WARRIOR) {
            // 2026-12-28：阿尔法敌人的受击反馈统一为红色细小月牙（不再用原叉斩+血滴）
            HeroSlashFx.impactRedCrescent(this, tc.x, tc.y - 2f, screenDeg);
        } else if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            HeroSlashFx.impactBlunt(this, tc.x, tc.y - 2f);
        } else if (Dungeon.hero.heroClass == HeroClass.ROGUE) {
            HeroThrustFx.impact(this, tc.x, tc.y - 2f);
        } else if (Dungeon.hero.heroClass == HeroClass.HUNTRESS) {
            // 环刃中心本来就比格子中心高 6px（见 HeroRing 构造器），命中反馈沿用同一中心
            HeroRingFx.impact(this, tc.x, tc.y - 6f);
        }
    }

    /**
     * 罗兰远程枪命中成功时调用（法杖实际造成伤害：Char.damage 的 Wand 分支；投掷武器命中：Hero.shoot）。
     * 只在真正命中时在敌人格生成血溅（thrust_impact.png + 血滴粒子），射空/被闪避不触发。
     */
    public void onGunHit(Char enemy) {
        if (enemy == null || Dungeon.level == null || Dungeon.hero == null) return;
        PointF tc = DungeonTilemap.tileCenterToWorld(enemy.pos);
        HeroThrustFx.impact(this, tc.x, tc.y - 2f);
    }

    /**
     * 主角 -> 目标格的 8 方向“朝右等效屏幕角”：右=0、右下=45、下=90、右上=-45、上=-90；
     * 左侧目标镜像为右向等效角（左=0、左上=-45、左下=45），由 HeroWeapon 内部根据 facingLeft() 做镜像/取负。
     * 新增武器/特效方向时统一用此函数取方向。
     */
    private float attackDirection(int cell) {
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

    /**
     * 近战攻击动作（只播武器动画，不生成命中特效；命中反馈统一走 onAttackHit）。
     * 参数为贴图、握把 gripX/gripY、握把到尖端 tipLen（像素）、可选手部轨迹 handPath、以及方向。
     * 贴图均在 android/src/main/assets/，生成/修改脚本在 D:\temp\luna-art\。
     */
    private void showWeapon(int cell) {
        float aim = attackDirection(cell);
        if (Dungeon.hero.heroClass == HeroClass.WARRIOR) {
            // 2026-12-28 用户要求：只有阿尔法持有红樱时才显示挥剑动画（weapon_warrior.png 28x5，
            // grip(6.5,2.5)，tipLen=21.5，8 方向挥砍弧）；不持有红樱时什么都不叠加 → 统一为空手挥击动画
            // （只用英雄自身的攻击帧动作，不画武器轨迹）。
            if (WornShortsword.isHeld(Dungeon.hero)) {
                HeroWeapon.showDirected(this, "weapon_warrior.png", 6.5f, 2.5f, 21.5f, aim);
            }
        } else if (Dungeon.hero.heroClass == HeroClass.MAGE) {
            // 罗兰枪刃 weapon_mage.png 48x12，grip(15.5,5.5)，tipLen=31，手部轨迹 MAGE_HAND_PATH
            HeroWeapon.showDirected(this, "weapon_mage.png", 15.5f, 5.5f, 31f, MAGE_HAND_PATH, aim);
        } else if (Dungeon.hero.heroClass == HeroClass.ROGUE) {
            // 拉弥亚长矛 weapon_rogue.png 100x13（原图 1622x203 预缩小，绘制比例 0.7≈70px）
            // 运行时直接缩小大图会因稀疏采样消失，所以必须用预缩小贴图；grip(38,9) 让矛身握得靠后显短
            HeroWeapon.showThrust(this, "weapon_rogue.png", 38f, 9f, 43f, 0.7f, aim);
        } else if (Dungeon.hero.heroClass == HeroClass.HUNTRESS) {
            // 露娜红黑环刃：不在手上，而是在目标格旋转（ring_huntress.png 16 帧 32x32，上下两半分层）
            HeroRing.show(this, cell);
        }
        // MAHOU_SHOUJO（灰鸦指挥官）暂未做武器攻击动画/特效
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
