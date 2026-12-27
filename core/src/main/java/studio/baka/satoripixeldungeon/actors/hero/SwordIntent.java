package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.SwordArmor;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SwordQiFx;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.HeroSprite;

/**
 * 第一角色阿尔法的核心被动“剑意状态”战斗部分（状态/球数据在 {@link SignalOrbs}，点击入口在 SignalOrbBar）。
 *
 * <p>【被动流程（用户需求）】
 * <ol>
 *   <li>三消蓝色信号球（一次点击消耗 3 个同色蓝球）→ {@code SignalOrbs.setBlueTripleReady(true)}；</li>
 *   <li>之后再“任意三消”（任意颜色的一次 3 连消，consumed == 3）→ 后撤并进入剑意状态：
 *       {@link #backstep()} 让自机向面向的反方向后撤 1 格（0.18s smoothstep 滑动 + 挥剑动画由外层已有攻击动作提供；
 *       落点越界/solid/不可通行/被占则原地后撤失败返回 false），同时 {@code SignalOrbs.enterSwordState()}：
 *       现有全部信号球转成剑意球（SWORD），最左额外 +2 个剑意球（上限 20），清除 blueTripleReady、swordState=true；
 *       同时挂 6 回合计时 Buff {@code SwordState}，到期 exitSwordState() 把剩余剑意球还原为随机普通球；</li>
 *   <li>剑意状态期间（6 回合）：后续普通攻击命中获得的信号球在 {@code SignalOrbs.gainRandom}
 *       里直接变成剑意球；</li>
 *   <li>消除剑意球（点击剑意球，消耗 consumed 个：散球 1 / 二连组 2 / 三连组 3）→ {@link #attack(int)}：
 *       朝自机<b>面向方向</b>释放单个<b>白色月牙剑气</b>，水平飞行最多 {@link SwordQiFx#MAX_TILES}=5 格
 *       （撞墙/不可通行格前停止，见 {@link SwordQiFx#launchForward}，素材 signal_slash_wave.png）；
 *       经过敌人格时对该敌人触发<b>受击反馈</b>（{@code HeroSprite.onAttackHit(mob)}，战士为 impactCross）
 *       并结算伤害；
 *       每个被消耗的剑意球造成一次 {@link #DMG_PCT}=200% 伤害（{@code round(hero.damageRoll() * 2.0)}，
 *       base>0 最低 1；base==0 时 damage(0) 显示 0），共 consumed 次独立伤害；</li>
 *   <li>释放剑气动作：{@link #attack} 调 {@code hero.sprite.attack(facingCell, () -> hero.sprite.idle())} 播放挥剑动画
 *       （朝面向方向前 1 格；不触发 onAttackComplete，不额外造成普通攻击）；</li>
 *   <li>释放剑气期间“霸体”：{@link #attack} 给英雄挂 {@link SwordArmor} <b>6 回合</b>
 *       （{@link SwordArmor#DURATION}=6f）——免疫攻击（Hero.damage 直接 return）、Paralysis / Vertigo
 *       （Hero.add 拦截）与击退（WandOfBlastWave.throwChar 跳过英雄）；重复释放刷新回 6 回合。</li>
 * </ol>
 *
 * <p>【怎么改】伤害百分比改 {@link #DMG_PCT}；剑气射程改 {@link SwordQiFx#MAX_TILES}（5 格）、飞行速度改 {@link SwordQiFx#SPEED}；
 * 剑意球“每个球打一次”改成“合并一次”就看 {@link #attack} 里的 hits/dmg 循环；
 * 后撤方向/时长看 {@link #backstep()} 与 {@link BackstepSlide}（{@link #BACKSTEP_TIME}=0.18s）。
 */
public class SwordIntent {

    /** 每个被消除的剑意球造成的伤害百分比：200% 攻击伤害。 */
    public static final float DMG_PCT = 2.0f;

    /** 后撤动画时长（秒），格式与 YellowOrbDash 最短滑动时长一致。 */
    public static final float BACKSTEP_TIME = 0.18f;

    /**
     * 消除剑意球时调用：给英雄挂 6 回合霸体 {@link SwordArmor}（免疫攻击/麻痹/眩晕/击退），对目标释放剑气；
     * 每个消耗的剑意球造成一次 200% 伤害（共 consumed 次独立伤害，目标死亡后剩余次数不再结算）。
     */
    public static void attack(int consumed) {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        if (!hero.isAlive()) return;

        // 释放过程中霸体（免疫攻击/麻痹/眩晕/击退），持续 SwordArmor.DURATION = 6 回合
        Buff.prolong(hero, SwordArmor.class, SwordArmor.DURATION);

        int hits = Math.max(1, Math.min(3, consumed));
        // 释放剑气时播放挥剑动作：HeroSprite.attack(cell, callback) 会播攻击帧 + showWeapon 方向挥砍，
        // 结束后回 idle；走 callback 重载不触发 onAttackComplete（不额外结算普通攻击/命中特效）。
        // 朝面向方向前 1 格挥砍（用户需求：向前方释放剑气）。
        if (hero.sprite != null) {
            boolean left = hero.sprite.facingLeft();
            int swingCell = hero.pos + (left ? -1 : 1);
            if (swingCell >= 0 && swingCell < Dungeon.level.length()) {
                hero.sprite.attack(swingCell, () -> hero.sprite.idle());
            }
        }
        // 剑气特效（用户需求）：向前方释放单个白色月牙剑气，沿面向方向飞行最多 5 格，
        // 经过敌人格时对敌人结算伤害并触发受击反馈（见 effects.SwordQiFx）。
        final int base = Math.max(0, hero.damageRoll());
        final int dmg = base <= 0 ? 0 : Math.max(1, Math.round(base * DMG_PCT));
        SwordQiFx.launchForward(hero, mob -> {
            if (mob == null || !mob.isAlive()) return;
            // 受击反馈：真实命中才触发（沿用战士近战命中反馈 HeroSlashFx.impactCross，敌人闪避与否都算被剑气打到）
            if (hero.sprite instanceof HeroSprite) {
                ((HeroSprite) hero.sprite).onAttackHit(mob);
            }
            for (int i = 0; i < hits; i++) {
                if (!mob.isAlive()) break;
                mob.damage(dmg, hero);
            }
        });
    }

    /**
     * 进入剑意状态时的“后撤”：自机向面向的反方向后退 1 格（0.18s smoothstep 滑动），
     * 到达后更新 pos/occupyCell/视野/镜头并 hero.spendAndNext(1f) 结算回合。
     *
     * @return true = 已启动后撤动画并接管回合消耗；false = 无法后撤（越界/墙/不可通行/被占/未就绪），
     *         调用方按普通信号球点击延迟结算回合。
     */
    public static boolean backstep() {
        if (Dungeon.hero == null || Dungeon.level == null) return false;
        Hero hero = Dungeon.hero;
        if (!hero.isAlive() || !hero.ready || hero.sprite == null || hero.sprite.parent == null) return false;

        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int hx = hero.pos % w, hy = hero.pos / w;
        // 面向左 -> 后撤向右(+1)；面向右 -> 后撤向左(-1)
        int dir = hero.sprite.facingLeft() ? 1 : -1;
        int bx = hx + dir;
        if (bx < 0 || bx >= w || hy < 0 || hy >= h) return false;
        int dest = hy * w + bx;
        if (Dungeon.level.solid[dest] || !Dungeon.level.passable[dest] || Actor.findChar(dest) != null) return false;
        if (dest == hero.pos) return false;

        hero.busy();
        hero.sprite.parent.add(new BackstepSlide(hero, hero.pos, dest));
        return true;
    }

    /** 后撤滑动动画：sprite 从 from 格 smoothstep 滑到 to 格，结束后更新位置/视野并 spendAndNext(1f)。 */
    private static class BackstepSlide extends Visual {
        private final Hero hero;
        private final int dest;
        private final PointF start, end;
        private float passed = 0f;

        BackstepSlide(Hero hero, int from, int dest) {
            super(0, 0, 0, 0);
            this.hero = hero;
            this.dest = dest;
            this.start = hero.sprite.worldToCamera(from);
            this.end = hero.sprite.worldToCamera(dest);
            // 与 YellowOrbDash.Slide 相同的坐标换算方式（worldToCamera 在该引擎里返回角色精灵的本地坐标）
        }

        @Override
        public void update() {
            super.update();
            if (hero == null || hero.sprite == null) {
                killAndErase();
                return;
            }
            passed += Game.elapsed;
            if (passed < BACKSTEP_TIME) {
                float t = passed / BACKSTEP_TIME;
                float e = t * t * (3f - 2f * t);
                hero.sprite.x = start.x + (end.x - start.x) * e;
                hero.sprite.y = start.y + (end.y - start.y) * e;
            } else {
                hero.sprite.point(end);
                killAndErase();
                hero.move(dest);
                Dungeon.level.occupyCell(hero);
                Dungeon.observe();
                GameScene.updateFog();
                Camera.main.panFollow(hero.sprite, 20f);
                hero.spendAndNext(1f);
            }
        }
    }
}
