package studio.baka.satoripixeldungeon.effects;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.mobs.Mob;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.sprites.HeroSprite;
import studio.baka.satoripixeldungeon.tiles.DungeonTilemap;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.utils.GLog;

import java.util.ArrayList;

/**
 * 第一角色阿尔法大招「次元斩」动作与攻击特效（用户 2026-12-28 提供参考视频 屏幕录制 2026-12-28 234428.mp4）。
 *
 * <p>本类只负责<b>演出</b>（动作 + 特效 + 音效），不结算伤害、不扣能量/回合；能量满才可释放与伤害结算
 * 在后续接入。当前由调试修改器「大招·方案A / 大招·方案B」预览。
 *
 * <p>【两套方案】（共用下方贴图与音效，时间轴见 {@link #buildStyleA()} / {@link #buildStyleB()}）
 * <ul>
 *   <li><b>方案 A（STYLE_A，6.7s，纯场内像素次元斩）</b>：
 *       0.00-0.80 蓄势（暗角 + 汇聚光刃 + 收缩环）→ 0.80 一闪（残影 + 长斜斩 + 闪屏）→
 *       1.00 黑洞球出现（0.80-2.05 保留完整台词/特写音频段，A 不插 CG，不提前打连斩）→
 *       2.05-4.30 七连次元斩（白芯粉边斩裂 + 暗红裂痕 + 左侧「连斩 ×N」）→ 4.30 横扫收束 →
 *       5.40 粉白终斩光环 + 震屏 + 闪屏 → 6.7 淡出结束；音频与 B 完全相同（0-6.60s 连续，台词完整）。</li>
 *   <li><b>方案 B（STYLE_B，真实 6.7s = 开场 CG 2.05s + 其他特效 4.65s，带特写 cut-in）</b>：
 *       0.00s 释放大招<b>优先亮 CG</b>：全屏纯黑底幕 + 特写 CG（横屏用 {@code alpha_ult_cutin.png} 1280×720；
 *       竖屏/小窗口宽高比 &lt; 0.95 改用 {@code alpha_ult_cutin_portrait.png} 720×1280 脸部特写；每帧按屏幕中心
 *       固定锚点 x/y 居中 cover 铺满，滑入/缩放/淡出），此时时间轴暂停，不生成/不更新任何其他特效，
 *       CG 上不叠任何斩线/闪屏；音效为参考视频
 *       0.00-2.05s 完整开场/台词段 → CG 消失后（真实 2.05s）才播其他特效：一闪 → 七连次元斩（2.30-4.10s）→
 *       4.30 横扫 → 5.40 终斩 → 6.7 结束；音频 0-6.60s 连续完整。</li>
 * </ul>
 *
 * <p>【素材】（脚本 {@code D:\temp\luna-art\make_alpha_ultimate_fx.py} 与 {@code make_alpha_ult_sfx.py}）
 * <ul>
 *   <li>贴图：{@code alpha_ult_slash.png} 亮白粉边斩裂、{@code alpha_ult_rift.png} 暗红裂痕、
 *       {@code alpha_ult_ring.png} 终斩光环、{@code alpha_ult_orb.png} 黑洞球、{@code alpha_ult_vignette.png} 暗角、
 *       {@code alpha_ult_flash.png} 闪屏、{@code alpha_ult_cutin.png} 横版特写 + {@code alpha_ult_cutin_portrait.png}
 *       竖版脸部特写（取自参考视频 1.8s 画面裁掉 HUD）；</li>
 *   <li>音效：{@code snd_alpha_ult_*.mp3} 6 段（charge/dash_cutin/cg/combo/sweep/finish），全部截自参考视频，
 *       覆盖 0-6.60s 完整台词与打击音（见 Assets.SND_ALPHA_ULT_* 与 Sample.load 列表）。</li>
 * </ul>
 *
 * <p>【实现】{@link Director}（不可见 Image）按时间轴逐帧触发事件：
 * <ul>
 *   <li>世界特效（斩线/裂痕/光环/黑洞/火花/残影）全部加到 {@code GameScene.ultimateLayer}：
 *       该层位于 fog（未知区域）与状态层之上、HUD 之下，避免特效被未探索黑色区域遮住；</li>
 *   <li>全屏演出（暗角/方案 B 深色底幕 + 特写 CG/闪屏/UI 斩线/连斩文字）全部加到
 *       {@code GameScene.ultimateUiLayer}（uiCamera，在所有 HUD 之上）。</li>
 * </ul>
 * 角色动作复用 {@code HeroSprite.attack(cell, idle)}（挥剑帧 + 红樱武器轨迹），残影复制当前英雄帧。
 * 碰撞/墙体不受影响（纯视觉，不改变 hero.pos）。方案 B 的 CG 使用 contain 适配：小窗口/竖屏按宽度
 * 整张显示（上下由深色底幕压暗），横屏 16:9 正好铺满。
 *
 * <p>【怎么改】两套时长看 {@link #A_TOTAL}/{@link #B_TOTAL}；各阶段时间点改 buildStyleA/B；
 * 斩击数量/角度/位置改 {@link #comboHit(int)} 里的常量数组；斩线大小改 SlashFx 的 len/thickness；
 * 颜色改各处的 0xRRGGBB；素材重生成改 make_alpha_ultimate_fx.py 后重编。
 */
public class AlphaUltimateFx {

    public static final int STYLE_A = 0;   // 纯场内像素次元斩（6.7s，音频与参考视频完整一致）
    public static final int STYLE_B = 1;   // 带全屏特写 cut-in（6.7s，贴着参考视频节奏）

    /** 方案 A 总时长（秒）= 名义时间（不暂停，等于真实时长）。 */
    public static final float A_TOTAL = 6.7f;
    /** 方案 B 名义时长（秒，CG 之后的其他特效时间）；真实总时长 = CG_DURATION + B_TOTAL = 6.7s。 */
    public static final float B_TOTAL = 4.65f;
    /** 方案 B 开场 CG 持续时间（秒）：释放大招先只亮 CG 2.05s，消失后才播其他特效。 */
    public static final float CG_DURATION = 2.05f;

    /** 大招名称（用户 2026-12-29）：阿尔法大招「渊裂之术」，共造成 750% 伤害。 */
    public static final String ULT_NAME = "渊裂之术";
    /** 大招基础总伤害倍率：750%（七连 7×50% + 横扫 200% + 终斩 200%；未选大招专精）。 */
    public static final float TOTAL_DAMAGE_PCT = 7.50f;
    /** 大招专精「终式·渊裂」：总伤害 750% → 900%（×1.2）。 */
    public static final float ULTIMATE_SPEC_MULT = 1.20f;

    /** 当前正在播放的导演；同一时间只允许一段大招演出。 */
    private static Director currentDirector;

    public static boolean isPlaying() {
        return currentDirector != null && currentDirector.parent != null;
    }

    /** 播放方案 A（纯场内像素次元斩，调试预览：不扣能量/回合）。 */
    public static boolean playA() {
        return play(STYLE_A, null);
    }

    /** 播放方案 B（带特写 cut-in，调试预览：不扣能量/回合）。 */
    public static boolean playB() {
        return play(STYLE_B, null);
    }

    /** 正式释放用：播放方案 A，演出结束后执行 onFinished（由大招按钮传入结算回合）。 */
    public static boolean playA(Runnable onFinished) {
        return play(STYLE_A, onFinished);
    }

    /** 正式释放用：播放方案 B，演出结束后执行 onFinished（由大招按钮传入结算回合）。 */
    public static boolean playB(Runnable onFinished) {
        return play(STYLE_B, onFinished);
    }

    public static boolean play(int style) {
        return play(style, null);
    }

    /**
     * 播放阿尔法大招演出。仅第一角色 WARRIOR 可用；本类只做动作/特效/音效，不直接结算伤害/能量。
     * 能量扣除与回合结算由调用方（ui/AlphaUltimateButton）负责；onFinished 在演出结束时回调（可为 null）。
     * 播放中再次调用会被忽略并返回 false。
     */
    public static boolean play(int style, Runnable onFinished) {
        if (Dungeon.hero == null || Dungeon.hero.sprite == null || Dungeon.level == null) return false;
        if (Dungeon.hero.heroClass != HeroClass.WARRIOR) {
            GLog.w("大招演出仅第一角色阿尔法可用。");
            return false;
        }
        if (!Dungeon.hero.isAlive()) return false;
        if (isPlaying()) return false;
        // 优先用 GameScene.ultimateLayer（在 fog 未知区域之上）；旧场景/无该层时退回 weaponLayer。
        Group layer = GameScene.ultimateLayer != null ? GameScene.ultimateLayer
                : (GameScene.weaponLayer != null ? GameScene.weaponLayer
                : (Dungeon.hero.sprite.parent instanceof Group ? (Group) Dungeon.hero.sprite.parent : null));
        if (layer == null) return false;

        Director d = new Director(style, layer, onFinished);
        currentDirector = d;
        layer.add(d);
        return true;
    }

    private static void playSound(String asset) {
        if (asset != null) Sample.INSTANCE.play(asset);
    }

    /** 加在 GameScene 最上层（ultimateUiLayer，uiCamera），用于暗角、闪屏、特写、连斩文字。 */
    private static void addUi(com.watabou.noosa.Gizmo g) {
        if (GameScene.ultimateUiLayer != null) {
            GameScene.ultimateUiLayer.add(g);
            return;
        }
        Scene scene = Game.scene();
        if (scene != null) scene.addToFront(g);
    }

    // ======================================================================
    // 时间轴导演
    // ======================================================================

    private static class Event {
        final float time;
        final Runnable action;

        Event(float time, Runnable action) {
            this.time = time;
            this.action = action;
        }
    }

    private static class Director extends Image {
        private final int style;
        private final float total;
        private final Hero hero;
        private final Mob target;
        private final PointF hc;      // 自机中心（世界坐标）
        private final PointF tc;      // 目标/斩击中心（世界坐标）
        private final float dir;      // 自机面向：+1 右 / -1 左
        private final int targetCell; // 挥剑动画朝向格
        private final Group world;
        private final ArrayList<Event> events = new ArrayList<>();
        private int next = 0;
        private float elapsed = 0f;
        private RenderedTextBlock comboLabel;
        // 方案 B 开场 CG：CG 期间时间轴暂停（优先亮 CG），CG 消失后才开始生成其他特效。
        private boolean cgActive = false;
        private float cgTimer = 0f;
        private Runnable onFinished;
        private RenderedTextBlock ultNameLabel;
        // 伤害（2026-12-29 修订）：以自机为圆心半径 6 格，只命中面向方向（特效方向）半区内的可见存活敌人；
        // 角色背后（与特效方向相反）的敌人不受伤。七连/横扫/终斩分段结算，共 750%
        /** 2026-12-29：大招范围——以自机为半径 6 格（Dungeon.level.distance），且仅面向（特效）方向半区。 */
        private static final int ULT_RANGE = 6;
        private final ArrayList<Mob> victims = new ArrayList<>();
        private final int baseDamage;
        private final float specDamageMult;
        private float damageCarry = 0f;

        Director(int style, Group world, Runnable onFinished) {
            super();
            this.style = style;
            this.world = world;
            this.onFinished = onFinished;
            this.hero = Dungeon.hero;
            this.target = pickFrontTarget(hero, ULT_RANGE);
            this.hc = hero.sprite.center();
            this.dir = hero.sprite.facingLeft() ? -1f : 1f;

            if (target != null) {
                PointF p = DungeonTilemap.tileCenterToWorld(target.pos);
                this.tc = new PointF(p.x, p.y - 2f);
                this.targetCell = target.pos;
            } else {
                this.tc = new PointF(hc.x + dir * 42f, hc.y - 4f);
                int w = Dungeon.level.width();
                int x = hero.pos % w;
                int y = hero.pos / w;
                int nx = Math.max(0, Math.min(w - 1, x + (int) dir));
                this.targetCell = y * w + nx;
            }
            this.baseDamage = Math.max(0, hero.damageRoll());
            // 专精「终式·渊裂」(HeroSubClass.ULTIMATE)：大招总伤害 ×1.2（750%→900%）
            this.specDamageMult = hero.subClass == HeroSubClass.ULTIMATE ? ULTIMATE_SPEC_MULT : 1f;
            // 2026-12-29：以自机为半径 6 格、仅面向方向（特效方向）半区内的可见存活敌人；
            // 与特效方向相反的背后敌人不进入 victims（不再以目标为中心波及身后）。
            if (target != null) {
                boolean left = hero.sprite.facingLeft();
                int w = Dungeon.level.width();
                int hx = hero.pos % w;
                for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
                    if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
                    if (!Dungeon.level.heroFOV[m.pos]) continue;
                    int d = Dungeon.level.distance(hero.pos, m.pos);
                    if (d <= 0 || d > ULT_RANGE) continue;
                    int dx = (m.pos % w) - hx;
                    if (!inFrontHalf(dx, left)) continue; // 正前方半区（含左右两侧）有效；仅反方向（背后）无效
                    victims.add(m);
                }
            }
            this.total = style == STYLE_B ? B_TOTAL : A_TOTAL;
            if (style == STYLE_B) buildStyleB();
            else buildStyleA();
        }

        private void at(float t, Runnable r) {
            events.add(new Event(t, r));
        }

        private void spawnWorld(Visual v) {
            world.add(v);
        }

        private void spawnUi(Visual v) {
            addUi(v);
        }

        /**
         * 2026-12-29：正方向半区判定——以 facingLeft 为前向轴，前向投影 >= 0 有效：
         * 正前方、正前方的左右两侧（垂直方向 dx=0）、左右斜前方都算命中范围；
         * 只有与前向相反的一侧（背后，投影 < 0）不命中。
         */
        private static boolean inFrontHalf(int dx, boolean facingLeft) {
            return (facingLeft ? -dx : dx) >= 0;
        }

        /**
         * 前方目标选择（用户 2026-12-29「攻击前方目标」）：自机面向（facingLeft）半区内最近的可视存活 ENEMY，
         * 范围 {@link #ULT_RANGE}=6 格；没有前方目标时返回 null（演出朝面向方向释放，不结算伤害）。
         */
        private static Mob pickFrontTarget(Hero hero, int range) {
            if (hero == null || hero.sprite == null || Dungeon.level == null) return null;
            boolean left = hero.sprite.facingLeft();
            int w = Dungeon.level.width();
            int hx = hero.pos % w;
            Mob best = null;
            int bestDist = Integer.MAX_VALUE;
            for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
                if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
                if (!Dungeon.level.heroFOV[m.pos]) continue;
                int d = Dungeon.level.distance(hero.pos, m.pos);
                if (d <= 0 || d > range) continue;
                int dx = (m.pos % w) - hx;
                if (!inFrontHalf(dx, left)) continue; // 只打面向半区（前方，含左右两侧）
                if (d < bestDist) {
                    bestDist = d;
                    best = m;
                }
            }
            return best;
        }

        /**
         * 大招分段伤害：每次按 pct（0.5=50%，2.0=200%）对释放瞬间锁定的目标们结算一次；
         * 用 carry 保存四舍五入余数，七连×50% + 横扫200% + 终斩200% 合计精确接近 750% × damageRoll。
         * 目标已死亡则跳过后续段数；baseDamage=0 时结算 0。
         */
        private void dealUltDamage(float pct) {
            if (victims.isEmpty()) return;
            int dmg;
            if (baseDamage <= 0) {
                dmg = 0;
            } else {
                float raw = baseDamage * pct * specDamageMult + damageCarry;
                dmg = Math.max(1, Math.round(raw));
                damageCarry = raw - dmg;
            }
            for (Mob m : victims) {
                if (m == null || !m.isAlive()) continue;
                m.damage(dmg, hero);
            }
        }

        private void showUltName() {
            if (ultNameLabel != null || PixelScene.uiCamera == null || Game.scene() == null) return;
            ultNameLabel = PixelScene.renderTextBlock(ULT_NAME, 10);
            ultNameLabel.hardlight(0xFFD0F0);
            ultNameLabel.camera = PixelScene.uiCamera;
            float x = PixelScene.align((PixelScene.uiCamera.width - ultNameLabel.width()) / 2f);
            ultNameLabel.setPos(x, PixelScene.uiCamera.height * 0.16f);
            addUi(ultNameLabel);
        }

        private void clearUltName() {
            if (ultNameLabel != null) {
                if (ultNameLabel.parent != null) ultNameLabel.killAndErase();
                ultNameLabel = null;
            }
        }

        /**
         * 方案 B：释放大招第一时间只亮 CG（全屏纯黑底幕 + CG，持续 {@link #CG_DURATION}=2.05s）；
         * 期间不生成/不更新任何其他特效，时间轴暂停，CG 上不叠任何斩线/闪屏。
         * 音效播放参考视频 0.00-2.05s 开场/台词段（snd_alpha_ult_cg.mp3），保证台词完整。
         */
        private void startCg() {
            if (cgActive) return;
            cgActive = true;
            cgTimer = 0f;
            playSound(Assets.SND_ALPHA_ULT_CG);
            // 底幕不透明纯黑（1.0），先加底幕后加 CG => CG 永远在最上层
            addUi(new DimFx(CG_DURATION, 1.0f));
            addUi(new CutInFx(CG_DURATION));
        }

        /** CG 消失后：接完整连斩音效，恢复时间轴，开始播放其他特效（一闪/连斩/横扫/终斩）。 */
        private void finishCg() {
            cgActive = false;
            cgTimer = 0f;
            playSound(Assets.SND_ALPHA_ULT_COMBO);
        }

        /** 方案 A：6.7 秒纯场内像素次元斩；音频与 B 完全相同（0-6.60s 连续、台词完整），只是不插 CG。 */
        private void buildStyleA() {
            at(0.00f, () -> {
                playSound(Assets.SND_ALPHA_ULT_CHARGE);
                spawnVignette(total);
                chargeFx(0.80f);
                showUltName();
            });
            at(1.40f, this::clearUltName);
            at(0.80f, () -> {
                playSound(Assets.SND_ALPHA_ULT_DASH_CUTIN);
                dashStrike();
            });
            // 0.80-2.05 为完整台词/特写段：A 不插 CG，场内保留黑洞球与蓄势暗角，不提前打连斩
            at(1.00f, () -> spawnOrbFx(total - 1.00f - 0.45f));
            at(2.05f, () -> {
                playSound(Assets.SND_ALPHA_ULT_COMBO);
                startComboVisual(false, 0f);
            });
            for (int i = 0; i < 7; i++) {
                final int n = i + 1;
                at(2.15f + i * 0.30f, () -> comboHit(n));
            }
            at(4.30f, () -> {
                playSound(Assets.SND_ALPHA_ULT_SWEEP);
                sweepStrike();
            });
            at(5.40f, () -> {
                playSound(Assets.SND_ALPHA_ULT_FINISH);
                finisher();
            });
        }

        /**
         * 方案 B：真实 6.7s = 开场 CG 2.05s + 其他特效 4.65s。
         * 0.00s 优先亮 CG（全屏纯黑底幕 + CG，独占最上层，期间无其他任何特效/时间轴不走）；
         * CG 消失后（真实 2.05s）才播其他特效：一闪 → 七连次元斩（真实 2.30-4.10s）→ 横扫（4.30s）→ 终斩（5.40s）。
         */
        private void buildStyleB() {
            // 方案 B 固定带开场 CG；设置里的「大招 CG」关闭时由 AlphaUltimateButton 改播方案 A（纯场内次元斩）
            at(0.00f, () -> startCg());
            // 以下名义时间在 CG 消失后才开始计时：真实时间 = CG_DURATION(2.05s) + 名义时间
            at(0.04f, () -> {
                spawnVignette(total);
                dashStrike(); // 真实 2.09s
                showUltName();
            });
            at(1.40f, this::clearUltName);
            at(0.15f, () -> startComboVisual(true, total - 0.15f - 0.45f)); // 真实 2.20s
            for (int i = 0; i < 7; i++) {
                final int n = i + 1;
                at(0.25f + i * 0.30f, () -> comboHit(n)); // 真实 2.30-4.10s
            }
            at(2.25f, () -> { // 真实 4.30s
                playSound(Assets.SND_ALPHA_ULT_SWEEP);
                sweepStrike();
            });
            at(3.35f, () -> { // 真实 5.40s
                playSound(Assets.SND_ALPHA_ULT_FINISH);
                finisher();
            });
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) {
                if (currentDirector == this) currentDirector = null;
                return;
            }
            // 方案 B 开场 CG 期间：时间轴暂停，只让 CG 播放（其他特效尚未生成）
            if (cgActive) {
                cgTimer += Game.elapsed;
                if (cgTimer >= CG_DURATION) finishCg();
                return;
            }
            elapsed += Game.elapsed;
            while (next < events.size() && elapsed >= events.get(next).time) {
                events.get(next).action.run();
                next++;
                if (cgActive) return; // 本帧刚触发 CG，后续事件等 CG 结束
            }
            if (elapsed >= total) {
                clearComboLabel();
                clearUltName();
                if (currentDirector == this) currentDirector = null;
                Runnable cb = onFinished;
                onFinished = null;
                if (cb != null) cb.run();
                killAndErase();
            }
        }

        // ---------------- 阶段实现 ----------------

        private void heroAttack() {
            if (hero != null && hero.sprite != null) {
                hero.sprite.attack(targetCell, () -> hero.sprite.idle());
            }
        }

        /** 0.0s 蓄力：暗角由 VignetteFx 负责；这里生成收缩光环 + 向心汇聚的光刃。 */
        private void chargeFx(float dur) {
            // 向自机收缩的粉红光环
            spawnWorld(new RingFx(hc.x, hc.y, 1.05f, 0.16f, 0.55f, 0f, dur, 0f, 0xFF6A9A, 0.85f));

            int n = 12;
            for (int i = 0; i < n; i++) {
                float ang = (float) (Math.PI * 2 * i / n + Random.Float(-0.25f, 0.25f));
                float radius = Random.Float(62f, 118f);
                float sx = hc.x + (float) Math.cos(ang) * radius;
                float sy = hc.y + (float) Math.sin(ang) * radius * 0.75f;
                float ex = hc.x + Random.Float(-5f, 5f);
                float ey = hc.y + Random.Float(-5f, 5f);
                int col = i % 3 == 0 ? 0xFFFFFF : (i % 3 == 1 ? 0xFF90D0 : 0xFF3A7A);
                spawnWorld(new ConvergeFx(sx, sy, ex, ey, Random.Float(dur * 0.62f, dur * 0.92f),
                        Random.Float(0f, dur * 0.16f), col));
            }
        }

        /** 0.45/0.80s 一闪：挥剑帧、红白残影链、贯穿目标的长斩线、闪屏。 */
        private void dashStrike() {
            heroAttack();
            float dx = tc.x - hc.x;
            float dy = tc.y - hc.y;
            float dist = (float) Math.hypot(dx, dy);
            float ang = (float) Math.toDegrees(Math.atan2(dy, dx));
            float midX = (hc.x + tc.x) * 0.5f;
            float midY = (hc.y + tc.y) * 0.5f;

            // 贯穿自机 -> 目标的一闪
            spawnWorld(new SlashFx("alpha_ult_slash.png", midX, midY, Math.max(170f, dist + 130f),
                    ang, 1.15f, 0.55f, 0.55f, 0xFFFFFF, 1.0f));
            spawnWorld(new SlashFx("alpha_ult_rift.png", midX, midY, Math.max(200f, dist + 170f),
                    ang + 1.5f, 1.25f, 0.62f, 0.6f, 0xFF70B0, 0.85f));
            // 目标处交叉小斩
            spawnWorld(new SlashFx("alpha_ult_slash.png", tc.x, tc.y, 150f, ang + 62f,
                    1.0f, 0.42f, 0.5f, 0xFFFFFF, 1.0f));

            // 自机 -> 目标 的 3 个残影
            for (int i = 0; i < 3; i++) {
                float t = 0.18f + i * 0.30f;
                float gx = hc.x + dx * t;
                float gy = hc.y + dy * t;
                int col = i == 0 ? 0xFF6A9A : (i == 1 ? 0xFFC0E8 : 0xFFFFFF);
                GhostFx g = new GhostFx((HeroSprite) hero.sprite, gx, gy, gx + 10f * dir, gy,
                        0.30f, 0.05f * i, col, 0.72f - 0.12f * i);
                spawnWorld(g);
            }
            spawnSparks(tc.x, tc.y, 14, 30f, 105f, 0.28f, 0.55f, 8f);
            spawnWorld(new PopFx("signal_slash_star.png", tc.x, tc.y, 0.38f, 1.5f,
                    0.0f, 0.30f, 0f, -120f, 0xFFB0E8, 0.95f));

            spawnUi(new FlashFx(0xFFFFFF, 0.45f, 0.18f));
            if (Camera.main != null) Camera.main.shake(2.2f, 0.14f);
        }

        /** 连斩开始：可选生成黑洞球 + 左侧「连斩 ×N」文字（音效由调用方按音频时间轴播放）。 */
        private void startComboVisual(boolean withOrb, float orbDuration) {
            if (withOrb) spawnOrbFx(Math.max(0.8f, orbDuration));

            if (PixelScene.uiCamera != null && Game.scene() != null) {
                comboLabel = PixelScene.renderTextBlock("连斩 ×0", 9);
                comboLabel.hardlight(0xFFD8F4);
                comboLabel.camera = PixelScene.uiCamera;
                comboLabel.setPos(18f, PixelScene.uiCamera.height * 0.34f);
                addUi(comboLabel);
            }
        }

        private void updateComboLabel(int n) {
            if (comboLabel == null || comboLabel.parent == null) return;
            comboLabel.text("连斩 ×" + n);
            comboLabel.setPos(18f, PixelScene.uiCamera.height * 0.34f);
        }

        private void clearComboLabel() {
            if (comboLabel != null) {
                if (comboLabel.parent != null) comboLabel.killAndErase();
                comboLabel = null;
            }
        }

        private static final float[] HIT_ANGLES = {68f, -52f, 24f, 108f, -18f, 82f, -72f};
        private static final float[] HIT_OX = {0f, -9f, 10f, -6f, 12f, -12f, 2f};
        private static final float[] HIT_OY = {-4f, 6f, -8f, 5f, 2f, -6f, 0f};

        /** 场内一次次元斩：亮斩 + 暗红裂痕 + 星爆 + 火花 + 偶发残影 + 连斩数；每次结算 50% 伤害（7 次共 350%）。 */
        private void comboHit(int n) {
            int i = (n - 1) % HIT_ANGLES.length;
            heroAttack();
            dealUltDamage(0.50f);

            float ang = HIT_ANGLES[i] + Random.Float(-5f, 5f);
            float cx = tc.x + HIT_OX[i];
            float cy = tc.y + HIT_OY[i];
            float len = Random.Float(170f, 225f);

            // 暗红裂痕先出现（稍长），亮白粉边斩线压在上面
            spawnWorld(new SlashFx("alpha_ult_rift.png", cx, cy, len + 34f, ang + 4f,
                    1.15f, 0.58f, 0.45f, 0xFF5A8A, 0.82f));
            spawnWorld(new SlashFx("alpha_ult_slash.png", cx, cy, len, ang,
                    1.05f, 0.46f, 0.55f, 0xFFFFFF, 1.0f));

            // 命中点星爆 + 火花
            spawnWorld(new PopFx("signal_slash_star.png", cx, cy, 0.30f, 1.25f,
                    0.0f, 0.26f, 0f, Random.Float(-160f, 160f),
                    n % 2 == 0 ? 0xFFFFFF : 0xFFB0E8, 0.9f));
            spawnSparks(cx, cy, 10, 24f, 95f, 0.22f, 0.48f, 6f);

            // 隔一次在目标周围留一个自机攻击帧残影，表现高速连斩
            if (n % 2 == 1) {
                float gx = tc.x + Random.Float(-18f, 18f);
                float gy = tc.y + Random.Float(-12f, 12f);
                GhostFx g = new GhostFx((HeroSprite) hero.sprite, gx - 14f * dir, gy,
                        gx + 14f * dir, gy, 0.26f, 0f, 0xFFB0E0, 0.48f);
                spawnWorld(g);
            }

            updateComboLabel(n);
            if (Camera.main != null) Camera.main.shake(1.1f + 0.15f * n, 0.07f);
        }

        /** 横扫收束：横贯镜头的长白/粉斩线 + 细红斩线 + 闪屏 + 震屏；结算 200% 伤害。 */
        private void sweepStrike() {
            clearComboLabel();
            heroAttack();
            dealUltDamage(2.00f);

            float wlen = Camera.main != null ? Math.max(420f, Camera.main.width * 1.15f) : 520f;
            float ang = -7f;
            spawnWorld(new SlashFx("alpha_ult_slash.png", tc.x, tc.y, wlen, ang,
                    1.15f, 0.52f, 0.62f, 0xFFFFFF, 1.0f));
            spawnWorld(new SlashFx("alpha_ult_rift.png", tc.x, tc.y, wlen * 0.96f, ang + 1.2f,
                    1.05f, 0.62f, 0.68f, 0xFF4A92, 0.7f));
            spawnWorld(new SlashFx("alpha_ult_slash.png", tc.x, tc.y - 11f, wlen * 0.9f, ang - 3f,
                    0.62f, 0.50f, 0.55f, 0xFF3060, 0.72f));

            // 自机在目标身后收刀的残影
            float gx = tc.x + 24f * dir;
            float gy = tc.y + 2f;
            spawnWorld(new GhostFx((HeroSprite) hero.sprite, gx - 30f * dir, gy, gx, gy,
                    0.32f, 0f, 0xFFFFFF, 0.62f));
            spawnSparks(tc.x, tc.y, 16, 35f, 140f, 0.30f, 0.55f, 4f);

            spawnUi(new FlashFx(0xFFD0F0, 0.28f, 0.18f));
            if (Camera.main != null) Camera.main.shake(2.6f, 0.16f);
        }

        /** 终斩：粉白大光环 + 交叉终斩 + 大量火花 + 白闪屏 + 震屏；结算 200% 伤害（合计 750%）。 */
        private void finisher() {
            heroAttack();
            dealUltDamage(2.00f);

            // 粉白终斩光环（世界坐标压扁成椭圆）
            spawnWorld(new RingFx(tc.x, tc.y, 0.35f, 2.55f, 0.56f, 0f, 0.92f, 0f, 0xFFFFFF, 1.0f));
            spawnWorld(new RingFx(tc.x, tc.y, 0.22f, 2.05f, 0.44f, 0.07f, 0.88f, 3f, 0xFFB0E8, 0.9f));
            spawnWorld(new RingFx(tc.x, tc.y, 0.50f, 1.55f, 0.60f, 0.02f, 0.55f, -4f, 0xFF5A9A, 0.6f));

            // 交叉终斩
            spawnWorld(new SlashFx("alpha_ult_slash.png", tc.x, tc.y, 250f, 32f,
                    1.35f, 0.55f, 0.55f, 0xFFFFFF, 1.0f));
            spawnWorld(new SlashFx("alpha_ult_slash.png", tc.x, tc.y, 210f, -58f,
                    1.15f, 0.52f, 0.55f, 0xFF70C0, 0.9f));

            spawnSparks(tc.x, tc.y, 34, 55f, 205f, 0.35f, 0.78f, 0f);

            spawnUi(new FlashFx(0xFFF2FF, 0.55f, 0.36f));
            if (Camera.main != null) Camera.main.shake(3.6f, 0.34f);
        }

        private void spawnVignette(float dur) {
            VignetteFx v = new VignetteFx(dur, 0.18f, dur - 0.45f);
            spawnUi(v);
        }

        /** 在目标右上方生成黑洞球（持续 duration 秒，淡入/呼吸/旋转/淡出）。 */
        private void spawnOrbFx(float duration) {
            spawnWorld(new OrbFx(tc.x + dir * 46f, tc.y - 32f, 0.62f, Math.max(0.8f, duration)));
        }

        private void spawnSparks(float cx, float cy, int count, float minSpeed, float maxSpeed,
                                 float minLife, float maxLife, float gravity) {
            int[] colors = {0xFFFFFF, 0xFFD0F0, 0xFF70B0, 0xFF2A6A, 0xC090FF};
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count + Random.Float(-0.35f, 0.35f);
                float sp = Random.Float(minSpeed, maxSpeed);
                float vx = (float) Math.cos(a) * sp;
                float vy = (float) Math.sin(a) * sp * 0.8f;
                int col = colors[Random.Int(colors.length)];
                float size = Random.Float(1.1f, 2.3f);
                spawnWorld(new SparkFx(cx + Random.Float(-4f, 4f), cy + Random.Float(-4f, 4f),
                        vx, vy, Random.Float(minLife, maxLife), size, col, gravity));
            }
        }
    }

    // ======================================================================
    // 世界坐标特效
    // ======================================================================

    /** 亮斩/裂痕：从 35% 长度快速弹出到全长，再淡出；中心旋转任意角度。 */
    private static class SlashFx extends Image {
        private final float baseX, baseY, sx1, sy, dur, fadeStart, alphaMax;
        private float life = 0f;

        SlashFx(String tex, float cx, float cy, float len, float angDeg, float thickness,
                float dur, float fadeStart, int color, float alphaMax) {
            super(tex);
            this.baseX = cx;
            this.baseY = cy;
            this.sx1 = Math.max(0.1f, len / width);
            this.sy = thickness;
            this.dur = dur;
            this.fadeStart = fadeStart;
            this.alphaMax = alphaMax;
            origin.set(width / 2f, height / 2f);
            angle = angDeg;
            scale.set(sx1 * 0.35f, sy);
            alpha(0f);
            if (color != 0xFFFFFF) hardlight(color);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float in = Math.min(1f, p / 0.16f);
            float e = 1f - (1f - in) * (1f - in);
            scale.set(sx1 * (0.35f + 0.65f * e), sy * (0.72f + 0.28f * e));
            x = baseX - origin.x;
            y = baseY - origin.y;
            float a;
            if (fadeStart <= 0f) a = 1f - p;
            else if (p <= fadeStart) a = 1f;
            else a = 1f - (p - fadeStart) / (1f - fadeStart);
            alpha(alphaMax * Math.min(1f, p / 0.05f) * Math.max(0f, a));
        }
    }

    /** 蓄力时从外围加速汇聚到自机的光刃。 */
    private static class ConvergeFx extends Image {
        private final float sx, sy, ex, ey, dur, alphaMax;
        private float delay, life = 0f;

        ConvergeFx(float sx, float sy, float ex, float ey, float dur, float delay, int color) {
            super("alpha_ult_slash.png");
            this.sx = sx;
            this.sy = sy;
            this.ex = ex;
            this.ey = ey;
            this.dur = dur;
            this.delay = delay;
            this.alphaMax = 0.75f;
            origin.set(width / 2f, height / 2f);
            angle = (float) Math.toDegrees(Math.atan2(ey - sy, ex - sx));
            scale.set(0.42f, 0.40f);
            alpha(0f);
            hardlight(color);
            x = sx - origin.x;
            y = sy - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = p * p; // 加速向内
            float cx = sx + (ex - sx) * e;
            float cy = sy + (ey - sy) * e;
            x = cx - origin.x;
            y = cy - origin.y;
            alpha(alphaMax * Math.min(1f, p / 0.12f) * (1f - p * 0.35f));
        }
    }

    /** 终斩/蓄力光环：可设置延迟、压扁比例（scaleY 乘数）、旋转与扩散。 */
    private static class RingFx extends Image {
        private final float baseX, baseY, s0, s1, flat, dur, spin, alphaMax;
        private float delay, life = 0f;

        RingFx(float cx, float cy, float s0, float s1, float flat, float delay, float dur,
               float spin, int color, float alphaMax) {
            super("alpha_ult_ring.png");
            this.baseX = cx;
            this.baseY = cy;
            this.s0 = s0;
            this.s1 = s1;
            this.flat = flat;
            this.delay = delay;
            this.dur = dur;
            this.spin = spin;
            this.alphaMax = alphaMax;
            origin.set(width / 2f, height / 2f);
            scale.set(s0, s0 * flat);
            angle = 0f;
            alpha(0f);
            if (color != 0xFFFFFF) hardlight(color);
            x = baseX - origin.x;
            y = baseY - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = 1f - (1f - p) * (1f - p);
            float s = s0 + (s1 - s0) * e;
            scale.set(s, s * flat);
            angle = spin * life;
            x = baseX - origin.x;
            y = baseY - origin.y;
            alpha(alphaMax * Math.min(1f, p / 0.10f) * (1f - p * 0.85f));
        }
    }

    /** 虚空黑洞球：缓慢旋转、呼吸式脉动、淡入淡出。 */
    private static class OrbFx extends Image {
        private final float baseX, baseY, baseScale, dur;
        private float life = 0f;

        OrbFx(float cx, float cy, float baseScale, float dur) {
            super("alpha_ult_orb.png");
            this.baseX = cx;
            this.baseY = cy;
            this.baseScale = baseScale;
            this.dur = Math.max(0.3f, dur);
            origin.set(width / 2f, height / 2f);
            scale.set(baseScale);
            alpha(0f);
            x = baseX - origin.x;
            y = baseY - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float aIn = Math.min(1f, life / 0.18f);
            float aOut = Math.min(1f, (dur - life) / 0.45f);
            alpha(Math.max(0f, Math.min(aIn, aOut)) * 0.95f);
            float s = baseScale * (1f + 0.075f * (float) Math.sin(life * 9f));
            scale.set(s);
            angle = 22f * life;
            x = baseX - origin.x;
            y = baseY - origin.y;
        }
    }

    /** 通用星爆/缩放帧（signal_slash_star.png 等）：0.3→1.3 放大并旋转淡出。 */
    private static class PopFx extends Image {
        private final float baseX, baseY, s0, s1, dur, startAngle, spinRate, alphaMax;
        private float delay, life = 0f;

        PopFx(String tex, float cx, float cy, float s0, float s1, float delay, float dur,
              float spin, float spinRate, int color, float alphaMax) {
            super(tex);
            this.baseX = cx;
            this.baseY = cy;
            this.s0 = s0;
            this.s1 = s1;
            this.delay = delay;
            this.dur = dur;
            this.startAngle = spin;
            this.spinRate = spinRate;
            this.alphaMax = alphaMax;
            origin.set(width / 2f, height / 2f);
            angle = startAngle;
            scale.set(s0);
            alpha(0f);
            if (color != 0xFFFFFF) hardlight(color);
            x = baseX - origin.x;
            y = baseY - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = 1f - (1f - p) * (1f - p);
            float s = s0 + (s1 - s0) * e;
            scale.set(s);
            angle = startAngle + spinRate * life;
            x = baseX - origin.x;
            y = baseY - origin.y;
            alpha(alphaMax * Math.min(1f, p / 0.08f) * (1f - p * p));
        }
    }

    /** 火花粒子：spark_white.png（3x3）染色 + 速度/重力 + 淡出。 */
    private static class SparkFx extends Image {
        private final float vx, dur, gravity, size;
        private float vy;
        private float life = 0f;
        private float cx, cy;

        SparkFx(float x, float y, float vx, float vy, float dur, float size, int color, float gravity) {
            super("spark_white.png");
            this.cx = x;
            this.cy = y;
            this.vx = vx;
            this.vy = vy;
            this.dur = dur;
            this.size = size;
            this.gravity = gravity;
            origin.set(width / 2f, height / 2f);
            scale.set(size, size);
            alpha(0f);
            if (color != 0xFFFFFF) hardlight(color);
            this.x = cx - origin.x;
            this.y = cy - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            cx += vx * Game.elapsed;
            cy += vy * Game.elapsed;
            vy += gravity * Game.elapsed;
            x = cx - origin.x;
            y = cy - origin.y;
            float p = life / dur;
            alpha(Math.max(0f, 1f - p * p));
            float s = size * (1f - 0.45f * p);
            scale.set(s, s);
        }
    }

    /** 自机攻击帧残影：复制当前英雄帧 + 染色，从起点滑到终点并淡出。 */
    private static class GhostFx extends Image {
        private final float sx, sy, ex, ey, dur, alphaMax;
        private float delay, life = 0f;

        GhostFx(HeroSprite hs, float sx, float sy, float ex, float ey, float dur, float delay,
                int color, float alphaMax) {
            super(hs.texture);
            flipHorizontal = hs.flipHorizontal;
            frame(hs.frame());
            scale.set(hs.scale.x, hs.scale.y);
            this.sx = sx;
            this.sy = sy;
            this.ex = ex;
            this.ey = ey;
            this.dur = dur;
            this.delay = delay;
            this.alphaMax = alphaMax;
            origin.set(width / 2f, height / 2f);
            hardlight(color);
            alpha(0f);
            x = sx - origin.x;
            y = sy - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                alpha(0f);
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float e = 1f - (1f - p) * (1f - p);
            float cx = sx + (ex - sx) * e;
            float cy = sy + (ey - sy) * e;
            x = cx - origin.x;
            y = cy - origin.y;
            alpha(alphaMax * Math.min(1f, p / 0.12f) * (1f - p));
        }
    }

    // ======================================================================
    // UI 层（uiCamera）特效
    // ======================================================================

    /** 全屏暗角：淡入 + 保持 + 结束前淡出；覆盖在 GameScene 最上层。 */
    private static class VignetteFx extends Image {
        private final float dur, fadeIn, fadeOutStart;
        private float life = 0f;

        VignetteFx(float dur, float fadeIn, float fadeOutStart) {
            super("alpha_ult_vignette.png");
            camera = PixelScene.uiCamera;
            x = 0f;
            y = 0f;
            float uw = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            float uh = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            scale.set(uw / width, uh / height);
            this.dur = dur;
            this.fadeIn = fadeIn;
            this.fadeOutStart = fadeOutStart;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float aIn = Math.min(1f, life / Math.max(0.01f, fadeIn));
            float aOut = life <= fadeOutStart ? 1f
                    : Math.max(0f, 1f - (life - fadeOutStart) / Math.max(0.01f, dur - fadeOutStart));
            alpha(aIn * aOut);
        }
    }

    /** 全屏闪屏：纯白贴图染色，快速淡出。 */
    private static class FlashFx extends Image {
        private final float startAlpha, dur;
        private float life = 0f;

        FlashFx(int color, float startAlpha, float dur) {
            super("alpha_ult_flash.png");
            camera = PixelScene.uiCamera;
            float uw = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            float uh = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            x = 0f;
            y = 0f;
            scale.set(uw / width, uh / height);
            hardlight(color);
            alpha(startAlpha);
            this.startAlpha = startAlpha;
            this.dur = dur;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            alpha(startAlpha * (1f - p));
        }
    }

    /** UI 层全屏斩线（用于方案 B 的特写 cut-in 上）：lenFrac = 相对屏幕宽度，thick = 屏幕高度比例。 */
    private static class UiSlashFx extends Image {
        private final float baseX, baseY, sx1, sy, dur, alphaMax;
        private float delay, life = 0f;

        UiSlashFx(float lenFrac, float thick, float centerYFrac, float angDeg, float delay, int color) {
            super("alpha_ult_slash.png");
            camera = PixelScene.uiCamera;
            float uw = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            float uh = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            baseX = uw * 0.5f;
            baseY = uh * centerYFrac;
            sx1 = Math.max(0.1f, uw * lenFrac / width);
            sy = Math.max(0.05f, uh * thick / height);
            dur = 0.38f;
            this.delay = delay;
            alphaMax = 1f;
            origin.set(width / 2f, height / 2f);
            angle = angDeg;
            scale.set(sx1 * 0.25f, sy);
            alpha(0f);
            if (color != 0xFFFFFF) hardlight(color);
            x = baseX - origin.x;
            y = baseY - origin.y;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            if (delay > 0f) {
                delay -= Game.elapsed;
                return;
            }
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float in = Math.min(1f, p / 0.14f);
            float e = 1f - (1f - in) * (1f - in);
            scale.set(sx1 * (0.25f + 0.75f * e), sy);
            x = baseX - origin.x;
            y = baseY - origin.y;
            alpha(alphaMax * Math.min(1f, p / 0.06f) * (1f - p * p));
        }
    }

    /** 方案 B 特写时的全屏深色底幕（压在 CG 下面，淡入淡出）。 */
    private static class DimFx extends Image {
        private final float dur, maxAlpha;
        private float life = 0f;

        DimFx(float dur, float maxAlpha) {
            super("alpha_ult_flash.png");
            camera = PixelScene.uiCamera;
            float uw = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            float uh = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            x = 0f;
            y = 0f;
            scale.set(uw / width, uh / height);
            hardlight(0x000000);
            this.dur = dur;
            this.maxAlpha = maxAlpha;
            alpha(0f);
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float aIn = Math.min(1f, life / 0.03f);
            float aOut = Math.min(1f, (dur - life) / 0.12f);
            alpha(maxAlpha * Math.min(aIn, aOut));
        }
    }

    /**
     * 方案 B 特写 cut-in：
     * <ul>
     *   <li>横屏/宽屏（宽高比 ≥ 0.95）：用 `alpha_ult_cutin.png`（1280×720 横版完整 CG），contain 铺满；</li>
     *   <li>竖屏/小窗口（宽高比 &lt; 0.95）：改用 `alpha_ult_cutin_portrait.png`（720×1280 竖版脸部特写，
     *       取自同一帧 CG 的脸部+上半身+持剑手臂裁切），保证小窗口也能清楚看到阿尔法的脸与主要特征。</li>
     * </ul>
     * 布局：不用 origin 旋转/缩放，直接按「屏幕中心固定锚点」计算每帧左上角 x/y（与 UI 元素/黑幕同一套
     * 可靠的 x/y/scale 写法）：scale 取 cover（铺满屏幕无黑边），x = (屏宽 - 缩放后宽)/2 + 滑入偏移，
     * y = (屏高 - 缩放后高)/2，保证任何窗口尺寸/竖屏/手机上都居中显示、不会跑出屏幕。
     */
    private static class CutInFx extends Image {
        private final float dur, cover, uw, uh;
        private float life = 0f;

        private static String pickAsset() {
            float w = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            float h = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            return (w / h < 0.95f) ? "alpha_ult_cutin_portrait.png" : "alpha_ult_cutin.png";
        }

        CutInFx(float dur) {
            super(pickAsset());
            camera = PixelScene.uiCamera;
            uw = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 640f;
            uh = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 360f;
            cover = Math.max(uw / width, uh / height);
            this.dur = dur;
            origin.set(0f, 0f);
            alpha(0f);
            layout(cover * 1.04f, 0f);
        }

        /** 固定屏幕中心：按当前缩放系数把 CG 左上角放在 (屏宽 - 宽)/2, (屏高 - 高)/2，再加滑入偏移。 */
        private void layout(float zoomScale, float slideFrac) {
            scale.set(zoomScale);
            x = (uw - width * zoomScale) / 2f + slideFrac * uw;
            y = (uh - height * zoomScale) / 2f;
        }

        @Override
        public void update() {
            super.update();
            if (parent == null) return;
            life += Game.elapsed;
            if (life >= dur) {
                killAndErase();
                return;
            }
            float p = life / dur;
            float in = Math.min(1f, life / 0.14f);
            float e = 1f - (1f - in) * (1f - in);
            float zoom = cover * (1.04f - 0.04f * e) * (1f + 0.015f * p);
            layout(zoom, (1f - e) * 0.08f);
            float aIn = Math.min(1f, life / 0.07f);
            float aOut = p <= 0.82f ? 1f : Math.max(0f, (1f - p) / 0.18f);
            alpha(aIn * aOut);
        }
    }
}
