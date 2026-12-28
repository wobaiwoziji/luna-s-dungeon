package studio.baka.satoripixeldungeon.windows;

import com.watabou.noosa.Game;
import com.watabou.utils.Random;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.HeroSubClass;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;
import studio.baka.satoripixeldungeon.effects.AlphaUltimateFx;
import studio.baka.satoripixeldungeon.items.BrokenSeal;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.items.weapon.WornShortsword;
import studio.baka.satoripixeldungeon.items.weapon.melee.Dagger;
import studio.baka.satoripixeldungeon.items.weapon.melee.MeleeWeapon;
import studio.baka.satoripixeldungeon.scenes.InterlevelScene;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.ScrollPane;
import studio.baka.satoripixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.utils.DebugCheats;
import studio.baka.satoripixeldungeon.utils.GLog;

import java.util.ArrayList;

/**
 * 调试修改器窗口（用户 2026-12-28：方便快速检验/调试）。
 * 入口：GameScene 左上角状态栏下方齿轮按钮（仅在暂停菜单输入游戏内开发者密码 1919810、DebugCheats.enabled=true 后显示）。
 *
 * <p>2026-12-29：窗口宽度按屏幕宽度自适应（手机竖屏不再左右溢出）；全部内容放进 ScrollPane 可上下滑动，
 * 底部「关闭」按钮固定在滚动区下方；ScrollPane 的 PointerController 会拦截点击，onClick 按 content 坐标转发给按钮。
 *
 * <p>功能：
 * <ul>
 *   <li>楼层：当前层 -1 / +1，以及跳至 5/10/15/20/25/30 层（InterlevelScene.JUMP 重新生成目标层）；</li>
 *   <li>金币：+100 / +1000 / 设为 99999 / 清空；</li>
 *   <li>锁血挂（{@link DebugCheats#godMode}）开关、一击必杀（{@link DebugCheats#oneHitKill}）开关；</li>
 *   <li>回满血；等级 +1、力量 +1（用户新增）；获得红樱（测试喂养/升阶）；获得近战武器（测试强化喂食）；</li>
 *   <li>意识：获得随机意识、获得「巴顿」/「达尔文」/「凯瑟琳」/「腓特烈」/「库莉珂」全套（1..6 号位）、获得意识卡槽；</li>
 *   <li>信号球调试：四色球各 +1（红/蓝/黄/剑意）、随机 +10 颗、清空信号球。</li>
 *   <li>阿尔法大招演出预览（2026-12-28）：大招A·场内（5.0s 纯场内像素次元斩）与
 *       大招B·特写（6.7s 带全屏 cut-in）；仅第一角色 WARRIOR 可用，只播动作/特效/音效，
 *       伤害结算后续接入（见 effects/AlphaUltimateFx）。</li>
 *   <li>阿尔法能量调试（2026-12-29）：能量 +15 / 能量 = 60（上限 60，达到 45 显示大招按钮）。</li>
 * </ul>
 */
public class WndDebugCheats extends Window {

    private static final float GAP = 1.2f;
    private static final float BTN_H = 13f;

    private final float contentWidth;
    private Component content;
    private final ArrayList<CheatButton> contentButtons = new ArrayList<>();
    private RenderedTextBlock status;
    private RedButton btnGod;
    private RedButton btnOneHit;
    private float pos;

    public WndDebugCheats() {
        super();

        // 2026-12-29：窗口宽度适配屏幕（避免手机竖屏左右溢出），全部按钮放进可滑动 ScrollPane
        float uiW = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 400f;
        float uiH = PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 240f;
        contentWidth = Math.min(136f, Math.max(80f, uiW - 6f));
        content = new Component();

        // 2026-12-29：标题与状态文字固定在窗口顶部（不放进 ScrollPane），避免滚动内容遮住顶部文本
        RenderedTextBlock title = PixelScene.renderTextBlock("调试修改器", 9);
        title.hardlight(Window.TITLE_COLOR);
        // 2026-12-29：顶部留白，标题/状态文字与窗口边框、下方按钮之间留出间距，不再被遮住
        title.setPos((contentWidth - title.width()) / 2f, 8f);
        add(title);

        status = PixelScene.renderTextBlock(6);
        status.maxWidth((int) Math.max(60f, contentWidth - 4f));
        // 2026-12-29：先写入状态文字（2 行）再计算 listTop，否则按空文本高度排版，第二行会被按钮列表遮住
        updateStatus();
        status.setPos(2f, title.bottom() + 6f);
        add(status);

        float listTop = status.bottom() + 8f;
        pos = 0f; // 以下按钮坐标改为 ScrollPane content 内部坐标（从 0 开始）

        row("楼层 -1", this::prevFloor, "楼层 +1", this::nextFloor);
        row("跳至 5 层", () -> jumpTo(5), "跳至 10 层", () -> jumpTo(10));
        row("跳至 15 层", () -> jumpTo(15), "跳至 20 层", () -> jumpTo(20));
        row("跳至 25 层", () -> jumpTo(25), "跳至 30 层", () -> jumpTo(30));
        row("金币 +100", () -> addGold(100), "金币 +1000", () -> addGold(1000));
        row("金币 = 99999", () -> setGold(99999), "金币清空", () -> setGold(0));

        btnGod = btn("锁血: 关", this::toggleGod);
        btnOneHit = btn("一击必杀: 关", this::toggleOneHit);
        addBtn(btnGod, 0, true);
        addBtn(btnOneHit, GAP + btnW(), false);
        pos += BTN_H + GAP;

        row("回满血", this::healFull, "获得红樱", this::giveHongYing);
        row("等级 +1", this::levelUp, "力量 +1", this::addStr);
        row("大招A·场内", () -> previewUlt(AlphaUltimateFx.STYLE_A),
                "大招B·特写", () -> previewUlt(AlphaUltimateFx.STYLE_B));
        row("能量 +15", this::addUltEnergy, "能量 = 60", this::fillUltEnergy);
        row("专精·大招", () -> setSubClass(HeroSubClass.ULTIMATE),
                "专精·核心被动", () -> setSubClass(HeroSubClass.CORE_PASSIVE));
        row("获得意识", this::giveMemory, "获得近战武器", this::giveMelee);
        row("获得巴顿全套", this::giveAllPatton, "获得达尔文全套", this::giveAllDarwin);
        row("获得凯瑟琳全套", this::giveAllCatherine, "获得腓特烈全套", this::giveAllFrederick);
        singleRow("获得库莉珂全套", this::giveAllKuriko);
        row("四色球各 +1", this::addAllOrbs, "清空信号球", this::clearOrbs);
        row("随机 10 颗球", this::addRandomOrbs, "获得意识卡槽", this::giveSeal);

        updateStatus();

        // 内容超出可用高度时滚动：滚动区高度最多 uiH-30，底部关闭按钮固定不滚
        content.setSize(contentWidth, Math.max(1f, pos));
        float maxPaneH = Math.max(60f, uiH - listTop - 24f);
        float paneH = Math.min(pos, maxPaneH);
        // 2026-12-29：必须先把窗口 resize 到最终尺寸，再对 ScrollPane setRect；
        // 否则 ScrollPane 按旧的 0 尺寸窗口相机计算 content camera 偏移，整个菜单会错位。
        resize((int) Math.ceil(contentWidth), (int) Math.ceil(listTop + paneH + 4f + 16f + 4f));

        // ScrollPane 的 PointerController 在上层会拦截点击，这里在 onClick（content 相机坐标）里手动转发到按钮
        ScrollPane list = new ScrollPane(content) {
            @Override
            public void onClick(float x, float y) {
                dispatchContentClick(x, y);
            }
        };
        add(list);
        list.setRect(0f, listTop, contentWidth, paneH);

        RedButton close = new RedButton("关闭", 7) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        close.setRect(0f, listTop + paneH + 4f, contentWidth, 16f);
        add(close);
    }

    @Override
    public void update() {
        super.update();
        updateStatus();
    }

    private float btnW() {
        return (contentWidth - GAP * 3f) / 2f;
    }

    /** 可被 ScrollPane.onClick 转发的按钮（记录动作；普通点击与转发都走 perform）。 */
    private static class CheatButton extends RedButton {
        private final Runnable action;

        CheatButton(String label, Runnable action) {
            super(label, 7);
            this.action = action;
        }

        void perform() {
            action.run();
        }

        @Override
        protected void onClick() {
            perform();
        }
    }

    private RedButton btn(String label, Runnable action) {
        CheatButton b = new CheatButton(label, action);
        b.setRect(0, 0, btnW(), BTN_H);
        contentButtons.add(b);
        return b;
    }

    /** ScrollPane 点击转发：按 content 相机坐标命中当前按钮（按钮随滚动内容移动，inside 用内容坐标）。 */
    private void dispatchContentClick(float x, float y) {
        for (CheatButton b : contentButtons) {
            if (b.parent == null || !b.visible || !b.active) continue;
            if (b.inside(x, y)) {
                b.perform();
                return;
            }
        }
    }

    private void addBtn(RedButton b, float x, boolean left) {
        b.setRect(x, pos, btnW(), BTN_H);
        content.add(b);
    }

    private void row(String l1, Runnable r1, String l2, Runnable r2) {
        RedButton b1 = btn(l1, r1);
        RedButton b2 = btn(l2, r2);
        addBtn(b1, 0, true);
        addBtn(b2, GAP + btnW(), false);
        pos += BTN_H + GAP;
    }

    /** 独占一整行的按钮（第五套意识按钮把两列排满后使用，宽度=contentWidth）。 */
    private void singleRow(String label, Runnable action) {
        CheatButton b = new CheatButton(label, action);
        b.setRect(0f, pos, contentWidth, BTN_H);
        contentButtons.add(b);
        content.add(b);
        pos += BTN_H + GAP;
    }

    private void updateStatus() {
        if (status == null) return;
        Hero hero = Dungeon.hero;
        String s = "楼层 " + Dungeon.depth + " ｜ 金币 " + Dungeon.gold
                + (hero != null ? " ｜ 等级 " + hero.lvl + " ｜ 力量 " + hero.STR() : "")
                + "\n锁血 " + (DebugCheats.godMode ? "开" : "关")
                + " ｜ 一击必杀 " + (DebugCheats.oneHitKill ? "开" : "关")
                + " ｜ 信号球 " + SignalOrbs.size();
        if (!s.equals(status.text())) {
            status.text(s);
        }
    }

    // ---------------- 楼层 ----------------
    private void prevFloor() {
        jumpTo(Dungeon.depth - 1);
    }

    private void nextFloor() {
        jumpTo(Dungeon.depth + 1);
    }

    private void jumpTo(int depth) {
        int target = Math.max(1, Math.min(30, depth));
        hide();
        InterlevelScene.jumpDepth = target;
        InterlevelScene.mode = InterlevelScene.Mode.JUMP;
        Game.switchScene(InterlevelScene.class);
    }

    // ---------------- 金币 ----------------
    private void addGold(int n) {
        Dungeon.gold = Math.max(0, Dungeon.gold + n);
        GLog.p("金币：" + Dungeon.gold);
        updateStatus();
    }

    private void setGold(int n) {
        Dungeon.gold = Math.max(0, n);
        GLog.p("金币：" + Dungeon.gold);
        updateStatus();
    }

    // ---------------- 开关 / 治疗 ----------------
    private void toggleGod() {
        DebugCheats.godMode = !DebugCheats.godMode;
        btnGod.text("锁血: " + (DebugCheats.godMode ? "开" : "关"));
        updateStatus();
    }

    private void toggleOneHit() {
        DebugCheats.oneHitKill = !DebugCheats.oneHitKill;
        btnOneHit.text("一击必杀: " + (DebugCheats.oneHitKill ? "开" : "关"));
        updateStatus();
    }

    private void healFull() {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        hero.HP = hero.HT;
        GLog.p("已回满血：" + hero.HP + "/" + hero.HT);
        updateStatus();
    }

    // ---------------- 等级 / 力量（用户 2026-12-28 新增） ----------------
    private void levelUp() {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        hero.earnExp(hero.maxExp(), null);   // 直接获得一整级经验：触发 lvl++/加血/加攻防等原有升级流程
        GLog.p("等级：" + hero.lvl);
        updateStatus();
    }

    private void addStr() {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        hero.STR++;
        GLog.p("力量：" + hero.STR());
        updateStatus();
    }

    // ---------------- 物品 / 信号球 ----------------
    private void giveHongYing() {
        if (Dungeon.hero == null) return;
        WornShortsword w = new WornShortsword();
        w.identify().collect();
        GLog.p("获得红樱（背包）");
    }

    private void giveSeal() {
        if (Dungeon.hero == null) return;
        new BrokenSeal().collect();
        GLog.p("获得意识卡槽（背包，可安装到护甲上）");
    }

    private void giveMemory() {
        if (Dungeon.hero == null) return;
        Memory m = Memory.randomCard();
        m.collect();
        GLog.p("获得意识：" + m.name() + "（背包）");
    }

    private void giveAllPatton() {
        giveSet(Memory.SET_PATTON, "巴顿");
    }

    private void giveAllDarwin() {
        giveSet(Memory.SET_DARWIN, "达尔文");
    }

    private void giveAllCatherine() {
        giveSet(Memory.SET_CATHERINE, "凯瑟琳");
    }

    private void giveAllFrederick() {
        giveSet(Memory.SET_FREDERICK, "腓特烈");
    }

    private void giveAllKuriko() {
        giveSet(Memory.SET_KURIKO, "库莉珂");
    }

    /** 调试：阿尔法能量 +15（上限 60；达到 45 时 GameScene 显示大招按钮）。 */
    private void addUltEnergy() {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        float before = hero.energy;
        hero.addEnergy(15f);
        if (Math.abs(hero.energy - before) < 0.0001f) {
            // 普通角色 addEnergy 不生效，调试直接加方便测试任何角色
            hero.energy = Math.min((float) Hero.MAX_ENERGY, hero.energy + 15f);
        }
        GLog.p("能量：" + hero.energyText() + "/" + Hero.MAX_ENERGY);
        updateStatus();
    }

    /** 调试：阿尔法能量直接设为上限 60。 */
    private void fillUltEnergy() {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        hero.energy = (float) Hero.MAX_ENERGY;
        GLog.p("能量：" + hero.energyText() + "/" + Hero.MAX_ENERGY + "（达到 " + (int) Math.ceil(hero.ultEnergyCost()) + " 可显示大招按钮）");
        updateStatus();
    }

    /** 调试：直接切换阿尔法专精（仅 WARRIOR；用于测试大招/核心被动两个方向）。 */
    private void setSubClass(HeroSubClass sub) {
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        if (hero.heroClass != HeroClass.WARRIOR) {
            GLog.w("专精切换仅第一角色阿尔法可用。");
            return;
        }
        hero.subClass = sub;
        GLog.p("阿尔法专精切换为：" + sub.title());
    }

    /** 阿尔法大招演出预览（只播动作/特效/音效；不扣能量/回合）。 */
    private void previewUlt(int style) {
        if (Dungeon.hero == null) return;
        if (Dungeon.hero.heroClass != HeroClass.WARRIOR) {
            GLog.w("大招演出仅第一角色阿尔法可用。");
            return;
        }
        if (AlphaUltimateFx.isPlaying()) {
            GLog.w("大招演出正在播放中。");
            return;
        }
        hide();
        if (!AlphaUltimateFx.play(style)) GLog.w("大招演出启动失败。");
    }

    /** 调试：给指定套装 1..6 号位各 1 张（背包满则掉在脚下）。 */
    private void giveSet(String setKey, String label) {
        if (Dungeon.hero == null) return;
        for (int slot = 1; slot <= Memory.SLOTS; slot++) {
            Memory m = new Memory(setKey, slot);
            if (!m.collect()) Dungeon.level.drop(m, Dungeon.hero.pos);
        }
        GLog.p("获得「" + label + "」全套 6 张意识（1..6 号位）");
    }

    private void giveMelee() {
        if (Dungeon.hero == null) return;
        MeleeWeapon w = new Dagger();
        w.identify().collect();
        GLog.p("获得近战武器：匕首（背包，可喂给红樱测试强化）");
    }

    private void addAllOrbs() {
        SignalOrbs.debugAdd(SignalOrbs.RED);
        SignalOrbs.debugAdd(SignalOrbs.BLUE);
        SignalOrbs.debugAdd(SignalOrbs.YELLOW);
        SignalOrbs.debugAdd(SignalOrbs.SWORD);
        updateStatus();
    }

    private void addRandomOrbs() {
        for (int i = 0; i < 10; i++) {
            SignalOrbs.debugAdd(Random.Int(4));
        }
        updateStatus();
    }

    private void clearOrbs() {
        SignalOrbs.debugClear();
        updateStatus();
    }
}
