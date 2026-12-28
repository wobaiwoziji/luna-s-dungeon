package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.buffs.Buff;
import studio.baka.satoripixeldungeon.actors.buffs.SignalBoost;
import studio.baka.satoripixeldungeon.actors.buffs.SwordArmor;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SwordQiFx;
import studio.baka.satoripixeldungeon.mechanics.Ballistica;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.sprites.HeroSprite;
import studio.baka.satoripixeldungeon.ui.QuickSlotButton;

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
 *       类似投掷物品<b>可选择攻击对象</b>，**攻击范围 {@link #ATTACK_RANGE}=20 格、不能穿墙**：
 *       优先 {@code QuickSlotButton.lastTarget}（玩家点选的可见敌人且距离 ≤ 20），否则视野内最近满足条件的敌人
 *       （私有 {@code pickTarget(hero)}，条件见 {@code isValidTarget}/{@code lineClear}）；发射单个<b>白色月牙剑气</b>
 *       沿 {@code Ballistica.MAGIC_BOLT} 投掷物路径飞向目标/撞墙即停（{@link SwordQiFx#launchAt}，
 *       素材 signal_slash_wave.png，约 27→35px 宽，不能穿过墙壁打下一个房间的敌人）；
 *       没有可见敌人则朝面向方向直飞最多 {@link SwordQiFx#FORWARD_TILES}=6 格（撞墙前停止，{@link SwordQiFx#launchForward}）；
 *       经过路径上的每个敌人时都先触发<b>受击反馈</b>（{@code HeroSprite.onAttackHit(mob)}，战士为 impactCross）
 *       再结算伤害（2026-12-29：剑气可穿透多个敌人，但不能穿墙）；</li>
 *   <li>强化状态下消除剑意球（SignalBoost 存在时）：额外释放 {@link #EXTRA_QI_COUNT}=2 段剑气，
 *       每段按消球数 1/2/3 造成 <b>8%/16%/24%</b> 攻击伤害
 *       （{@code round(hero.damageRoll() * consumed * EXTRA_QI_PCT_PER_ORB)}，base&gt;0 最低 1），
 *       错峰 0.08s/0.16s 发射，每段同样可穿透路径上的多个敌人并带受击反馈；
 *       每个被消耗的剑意球造成一次 {@link #DMG_PCT}=200% 伤害（{@code round(hero.damageRoll() * 2.0)}，
 *       base>0 最低 1；base==0 时 damage(0) 显示 0），共 consumed 次独立伤害；</li>
 *   <li>释放剑气动作：{@link #attack} 调 {@code hero.sprite.attack(cell, () -> hero.sprite.idle())} 播放挥剑动画
 *       （有目标朝目标格，否则朝面向方向前 1 格；不触发 onAttackComplete，不额外造成普通攻击）；</li>
 *   <li>释放剑气期间“霸体”：{@link #attack} 给英雄挂 {@link SwordArmor} <b>6 回合</b>
 *       （{@link SwordArmor#DURATION}=6f）——免疫攻击（Hero.damage 直接 return）、Paralysis / Vertigo
 *       （Hero.add 拦截）与击退（WandOfBlastWave.throwChar 跳过英雄）；重复释放刷新回 6 回合。</li>
 *   <li>凯瑟琳 2 件套：三消剑意球（consumed == 3）时，在命中回调伤害结算前对命中的敌人调用
 *       {@code CatherineSet.tryDefenseDown(hero, singletonList(mob))}（防御 -20%，持续 8 回合、全局 10 回合冷却）。</li>
 * </ol>
 *
 * <p>【怎么改】伤害百分比改 {@link #DMG_PCT}；剑气射程改 {@link SwordQiFx#FORWARD_TILES}（无目标时 6 格，有目标时直飞目标格）、飞行速度改 {@link SwordQiFx#SPEED}；
 * 剑意球“每个球打一次”改成“合并一次”就看 {@link #attack} 里的 hits/dmg 循环；
 * 后撤方向/时长看 {@link #backstep()} 与 {@link BackstepSlide}（{@link #BACKSTEP_TIME}=0.18s）。
 */
public class SwordIntent {

    /** 每个被消除的剑意球造成的伤害百分比：200% 攻击伤害。 */
    public static final float DMG_PCT = 2.0f;

    /** 后撤动画时长（秒），格式与 YellowOrbDash 最短滑动时长一致。 */
    public static final float BACKSTEP_TIME = 0.18f;

    /** 剑气攻击范围（用户需求）：20 格（与自机切比雪夫距离 ≤ 20 的可见敌人；且不能穿墙，见 SwordQiFx.launchAt）。 */
    public static final int ATTACK_RANGE = SwordQiFx.RANGE_TILES;

    /**
     * 强化状态（SignalBoost）下消除剑意球额外释放的剑气段数（用户需求 2026-12-28）：
     * 额外剑气每段按消球数造成 8%/16%/24% 攻击伤害，见 {@link #EXTRA_QI_PCT_PER_ORB}。
     */
    public static final int EXTRA_QI_COUNT = 2;
    /** 强化状态额外剑气每段伤害：消球数 1/2/3 → 8%/16%/24%（consumed * 0.08）。 */
    public static final float EXTRA_QI_PCT_PER_ORB = 0.08f;
    /** 额外剑气错开发射的间隔（秒），与主剑气形成多段视觉。 */
    private static final float EXTRA_QI_STAGGER = 0.08f;

    /**
     * 消除剑意球时调用：给英雄挂 6 回合霸体 {@link SwordArmor}（免疫攻击/麻痹/眩晕/击退），对目标释放剑气；
     * 每个消耗的剑意球造成一次 200% 伤害（共 consumed 次独立伤害，目标死亡后剩余次数不再结算）。
     */
    public static void attack(int consumed) {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        if (!hero.isAlive()) return;

        // 释放过程中霸体（免疫攻击/麻痹/眩晕/击退），持续 SwordArmor.DURATION = 6 回合；
        // 专精「赤渊-刀光意」(CORE_PASSIVE) 延长到 9 回合（×1.5）
        float armorDur = SwordArmor.DURATION * (hero.subClass == HeroSubClass.CORE_PASSIVE ? 1.5f : 1f);
        Buff.prolong(hero, SwordArmor.class, armorDur);

        int hits = Math.max(1, Math.min(3, consumed));
        // 目标选择（用户需求：剑气类似投掷物品，可以选择攻击对象；攻击范围 20 格；不能穿墙打下一个房间的敌人）：
        // 优先玩家点选的 QuickSlotButton.lastTarget（活着、ENEMY、在 heroFOV 内、距离 ≤ 20、直线无墙阻挡），
        // 否则视野内最近满足同样条件的敌人；都没有则朝面向方向直飞（SwordQiFx.launchForward，撞墙停）。
        Mob target = pickTarget(hero);
        // 释放剑气时播放挥剑动作：HeroSprite.attack(cell, callback) 会播攻击帧 + showWeapon 方向挥砍，
        // 结束后回 idle；走 callback 重载不触发 onAttackComplete（不额外结算普通攻击/命中特效）。
        if (hero.sprite != null) {
            int swingCell;
            if (target != null) {
                swingCell = target.pos;
            } else {
                boolean left = hero.sprite.facingLeft();
                swingCell = hero.pos + (left ? -1 : 1);
            }
            if (swingCell >= 0 && swingCell < Dungeon.level.length()) {
                hero.sprite.attack(swingCell, () -> hero.sprite.idle());
            }
        }
        // 剑气特效（用户需求）：单个白色月牙剑气飞向选中的敌人（或向前方直飞），
        // 经过路径上每个敌人时先触发受击反馈再结算伤害（见 effects.SwordQiFx）。
        final int base = Math.max(0, hero.damageRoll());
        // 专精「赤渊-刀光意」(CORE_PASSIVE)：剑意球剑气 200% → 260%（×1.3）
        final float dmgPct = DMG_PCT * (hero.subClass == HeroSubClass.CORE_PASSIVE ? 1.3f : 1f);
        final int dmg = base <= 0 ? 0 : Math.max(1, Math.round(base * dmgPct));
        SwordQiFx.HitListener listener = mob -> {
            if (mob == null || !mob.isAlive()) return;
            // 受击反馈：命中即触发（沿用战士近战命中反馈 HeroSlashFx.impactCross）
            if (hero.sprite instanceof HeroSprite) {
                ((HeroSprite) hero.sprite).onAttackHit(mob);
            }
            // 用户 2026-12-28：「凯瑟琳」2 件套：剑意球 3 消命中目标时施加破防（防御 -20%，8 回合，10 回合冷却）
            if (consumed >= 3) CatherineSet.tryDefenseDown(hero, java.util.Collections.singletonList(mob));
            for (int i = 0; i < hits; i++) {
                if (!mob.isAlive()) break;
                mob.damage(dmg, hero);
            }
        };
        if (target != null) {
            SwordQiFx.launchAt(hero, target.pos, listener);
        } else {
            SwordQiFx.launchForward(hero, listener);
        }

        // 强化状态（SignalBoost）下消除剑意球：额外释放剑气（用户需求 2026-12-28）。
        // 每段额外剑气按消球数造成 8%/16%/24% 攻击伤害（round(base * consumed * 0.08)，base>0 最低 1），
        // 同样可穿透路径上的多个敌人并触发受击反馈；错峰发射（EXTRA_QI_STAGGER）便于看清多段。
        if (hero.buff(SignalBoost.class) != null) {
            // 专精「赤渊-刀光意」：强化状态额外剑气每段 8/16/24% → 12/24/36%（×1.5）
            float specMult = SignalBoost.isSignalBoostSpec(hero) ? 1.5f : 1f;
            float extraPct = Math.max(1, Math.min(3, consumed)) * EXTRA_QI_PCT_PER_ORB * specMult;
            final int extraDmg = base <= 0 ? 0 : Math.max(1, Math.round(base * extraPct));
            for (int i = 0; i < EXTRA_QI_COUNT; i++) {
                float delay = EXTRA_QI_STAGGER * (i + 1);
                SwordQiFx.HitListener extraListener = mob -> {
                    if (mob == null || !mob.isAlive()) return;
                    if (hero.sprite instanceof HeroSprite) {
                        ((HeroSprite) hero.sprite).onAttackHit(mob);
                    }
                    mob.damage(extraDmg, hero);
                };
                if (target != null) {
                    SwordQiFx.launchAt(hero, target.pos, extraListener, delay);
                } else {
                    SwordQiFx.launchForward(hero, extraListener, delay);
                }
            }
        }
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

    /**
     * 剑气目标选择（类似投掷物品）：优先 QuickSlotButton.lastTarget，否则最近敌人；
     * 条件：存活 ENEMY、在 heroFOV 内、与自机切比雪夫距离 ≤ {@link SwordQiFx#RANGE_TILES}=20、
     * 并且投掷物路径上没有地形阻挡（{@link #lineClear}，不能穿墙打下一个房间的敌人）。
     */
    private static Mob pickTarget(Hero hero) {
        Char last = QuickSlotButton.lastTarget;
        if (last instanceof Mob && isValidTarget(hero, (Mob) last)) {
            return (Mob) last;
        }
        Mob best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (!isValidTarget(hero, m)) continue;
            int d = Dungeon.level.distance(hero.pos, m.pos);
            if (d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        return best;
    }

    private static boolean isValidTarget(Hero hero, Mob m) {
        if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) return false;
        if (m.pos == hero.pos || !Dungeon.level.heroFOV[m.pos]) return false;
        if (Dungeon.level.distance(hero.pos, m.pos) > ATTACK_RANGE) return false;
        return lineClear(hero.pos, m.pos);
    }

    /**
     * 类似投掷物品：用 Ballistica.MAGIC_BOLT（STOP_CHARS | STOP_TERRAIN）检查自机到目标格的投掷路径，
     * 墙壁/不可通行地形或中途其他角色都会挡住（collisionPos != to → 不能打墙后/下一个房间的敌人）。
     */
    private static boolean lineClear(int from, int to) {
        Ballistica line = new Ballistica(from, to, Ballistica.MAGIC_BOLT);
        return line.collisionPos != null && line.collisionPos == to;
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
