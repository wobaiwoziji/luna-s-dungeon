package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.effects.SignalRedSlashFx;
import studio.baka.satoripixeldungeon.scenes.GameScene;

/**
 * 红色信号球的伤害机制（用户需求：按消球数造成 25%/50%/75% 攻击伤害；三消时额外造成 75% 伤害，并将目标击飞）。
 *
 * <p>触发：{@code SignalOrbBar.OrbButton.onClick()} 点击红球时，在 {@code SignalRedSlashFx.show()}
 * 之后调用 {@link #use(int)}，参数为本点击实际消耗的红球数（散球 1 / 二连组 2 / 三连组 3）。
 * <b>“三消”的定义 = 一次点击消耗 3 个同色信号球</b>（点击三连组，consumed == 3）。
 *
 * <p>规则：
 * <ul>
 *   <li>目标：与红色斩击特效同一个目标（{@link SignalRedSlashFx#pickTarget(Hero)}：优先
 *       QuickSlotButton.lastTarget，否则视野内最近 ENEMY 敌人）；没有可见敌人 → 不结算伤害（特效仍播）。</li>
 *   <li>基础伤害 = {@code hero.damageRoll()}（当前武器/徒手的一次攻击伤害骰，含力量/狂怒等常规加成）。</li>
 *   <li>伤害百分比：1 消 = 25%，2 消 = 50%，3 消 = 75%（{@code round(base * pct)}，四舍五入；
 *       base&gt;0 时最低 1 点，避免 25% 被舍成 0 被误认为“没伤害”；base==0 时也照常调用 damage(0) 显示 “0”）。</li>
 *   <li>目标不可见（不在 heroFOV）时不会结算伤害也不会选它：见 {@link SignalRedSlashFx#pickTarget}；
 *       此时红球只播自机前方的剑气特效。</li>
 *   <li>三消（一次消 3 个同色红球）：<b>先击飞 1 格</b>（见下，目标此刻一定还活着，之后伤害即使致死也会被打飞
 *       出去），再结算 75% 伤害并<b>额外</b>结算一次 75% 伤害（两次独立 damage 调用，共 150%，显示两次伤害数字）。</li>
 *   <li>击飞实现（{@link #KNOCK_POWER}=1 格）：
 *       <ul>
 *         <li>方向：自机 → 目标 的 8 方向 sign；目标格向该方向再走 1 格 = 落点；</li>
 *         <li>落点不合法（越界 / solid / 不可通行 / 被其他角色占据）→ 不移动（撞墙不飞）；</li>
 *         <li>合法 → 用 {@link KnockSlide}（Visual 子类，0.15s smoothstep 滑动）把目标精灵滑到落点，
 *             动画结束才更新 {@code target.pos} + {@code Dungeon.level.occupyCell} + {@code Dungeon.observe()}
 *             + {@code GameScene.updateFog()}。直接自己滑动+落位，不走 Actor/Pushing 延迟调度，
 *             避免从 UI 点击回调里调度延迟 actor 时击退不生效的问题（且腿短 1 格足够）。</li>
 *       </ul>
 *   </li>
 *   <li>伤害来源记为 Hero（保留击杀/经验归属）；不经过敌人 drRoll 闪避（红球攻击必中）。</li>
 * </ul>
 * 改数值：百分比看 {@link #damagePercent(int)}；额外伤害看 {@link #EXTRA_TRIPLE_PCT}；击飞格数改 {@link #KNOCK_POWER}
 * （当前算法写死 1 格，改多格需把落点改成沿方向走 KNOCK_POWER 格并检查沿途格子）。
 */
public class RedOrbAttack {

    /** 普通三消伤害百分比：25%/50%/75% = 消球数 * 25%。 */
    public static final float PCT_PER_ORB = 0.25f;
    /** 三消时额外造成的伤害百分比（再打一次 75%）。 */
    public static final float EXTRA_TRIPLE_PCT = 0.75f;
    /** 三消击飞距离（格数）：用户要求只需要击飞一格。 */
    public static final int KNOCK_POWER = 1;

    public static float damagePercent(int consumed) {
        return Math.max(1, Math.min(3, consumed)) * PCT_PER_ORB;
    }

    /** 点击红球时调用：按消耗红球数结算伤害；三消先击飞 1 格，再 75% + 额外 75% 伤害。 */
    public static void use(int consumed) {
        if (Dungeon.hero == null || Dungeon.level == null) return;
        Hero hero = Dungeon.hero;
        if (!hero.isAlive()) return;

        Mob target = SignalRedSlashFx.pickTarget(hero);
        if (target == null) return;

        int base = hero.damageRoll();
        if (base < 0) base = 0;

        // 三消：先击飞 1 格（此刻目标必然还活着；之后伤害即使把它打死也照常结算）
        if (consumed >= 3 && target.isAlive()) {
            knockAway(hero, target);
        }

        // 1/2/3 消 -> 25%/50%/75%。四舍五入后若为 0（例如基础伤害 1 的 25%）按最低 1 点结算，
        // 不会出现“点了红球完全没反应、连 0 都不显示”的情况；base==0 时也调用 damage(0) 让目标显示“0”。
        int dmg = scaledDamage(base, damagePercent(consumed));
        target.damage(dmg, hero);

        if (consumed >= 3) {
            // 三消额外 75% 伤害（独立一次伤害）
            if (target.isAlive()) {
                int extra = scaledDamage(base, EXTRA_TRIPLE_PCT);
                target.damage(extra, hero);
            }
        }
    }

    /** 按百分比缩放伤害：base>0 时最低 1 点（避免 25% 四舍五入成 0 被当成“没伤害”）；base<=0 返回 0。 */
    private static int scaledDamage(int base, float pct) {
        if (base <= 0) return 0;
        return Math.max(1, Math.round(base * pct));
    }

    /** 把目标沿自机->目标方向击退 KNOCK_POWER(=1) 格；落点不可站立时不移动。 */
    private static void knockAway(Hero hero, Char target) {
        if (target == null || target.sprite == null || target.sprite.parent == null) return;
        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int tx = target.pos % w, ty = target.pos / w;
        int sx = Integer.signum(tx - (hero.pos % w));
        int sy = Integer.signum(ty - (hero.pos / w));
        if (sx == 0 && sy == 0) return;
        int nx = tx + sx * KNOCK_POWER, ny = ty + sy * KNOCK_POWER;
        if (nx < 0 || nx >= w || ny < 0 || ny >= h) return;
        int dest = ny * w + nx;
        if (Dungeon.level.solid[dest] || !Dungeon.level.passable[dest]) return;
        if (Actor.findChar(dest) != null) return;
        // 自己做的滑动 + 落位（0.15s）；不依赖 Actor 延迟调度，UI 点击调用也一定生效
        target.sprite.parent.add(new KnockSlide(target, target.pos, dest));
    }

    /** 击退滑动动画：把目标精灵从 from 格平滑滑到 to 格（smoothstep），结束更新 pos/occupyCell/视野。 */
    private static class KnockSlide extends Visual {
        private static final float DURATION = 0.15f;
        private final Char ch;
        private final int dest;
        private final PointF start, end;
        private float passed = 0f;

        KnockSlide(Char ch, int from, int dest) {
            super(0, 0, 0, 0);
            this.ch = ch;
            this.dest = dest;
            this.start = ch.sprite.worldToCamera(from);
            this.end = ch.sprite.worldToCamera(dest);
        }

        @Override
        public void update() {
            super.update();
            if (ch == null || ch.sprite == null) {
                killAndErase();
                return;
            }
            passed += Game.elapsed;
            if (passed < DURATION) {
                float t = passed / DURATION;
                float e = t * t * (3f - 2f * t);   // smoothstep
                ch.sprite.x = start.x + (end.x - start.x) * e;
                ch.sprite.y = start.y + (end.y - start.y) * e;
            } else {
                ch.sprite.point(end);
                killAndErase();
                if (ch.pos != dest) {
                    ch.pos = dest;
                    Dungeon.level.occupyCell(ch);
                    Dungeon.observe();
                    GameScene.updateFog();
                }
            }
        }
    }
}
