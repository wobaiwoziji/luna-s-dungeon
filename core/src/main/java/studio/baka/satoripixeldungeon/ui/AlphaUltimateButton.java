package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Button;
import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.hero.Hero;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.KurikoSet;
import studio.baka.satoripixeldungeon.effects.AlphaUltimateFx;
import studio.baka.satoripixeldungeon.scenes.PixelScene;

/**
 * 阿尔法大招按钮（用户 2026-12-29）：只有阿尔法能量 ≥ {@link Hero#ULT_ENERGY}=45 时才在 GameScene 显示
 * （可见性由 GameScene.update 控制）。图标使用用户提供的白色斩击线稿 {@code alpha_ult_icon.png}，
 * 外圈为脉冲光环 {@code alpha_ult_ring.png} + 黑洞底 {@code alpha_ult_orb.png}。
 *
 * <p>点击：检查英雄 ready / 能量 ≥门槛（45 或库莉珂 2 件套 36）/ 未在演出中 → 扣除能量 → hero.busy() 锁输入 →
 * 按设置「大招 CG」选择方案 B（开，{@code playB(onFinished)}）或方案 A（关，{@code playA(onFinished)}）→ 演出结束后
 * {@code hero.spendAndNext(1f)} 结算 1 回合。能量不足/未就绪/演出中点击无效。
 *
 * <p>2026-12-29：光环在图标下方自转（origin 设为贴图中心）；图标下方另加淡蓝色透明雷达
 * {@code alpha_ult_radar.png}（静态盘+网格）与 {@code alpha_ult_radar_sweep.png}（顺时针扫描拖尾，
 * 每 4 秒一圈），贴图由 {@code D:\temp\luna-art\make_alpha_ult_radar.py} 生成。
 * 尺寸/外观改 createChildren/layout/update 里的 36/30/22；扣能量与释放逻辑在 onClick。
 */
public class AlphaUltimateButton extends Button {

    private static final float SIZE = 30f;
    private static final float HALO_SIZE = 42f; // 2026-12-29：光环套在雷达/按钮最外沿（约 15.6px 半径，略大于雷达 15px）
    private static final float ORB_SIZE = 30f;
    private static final float ICON_SIZE = 22f;

    private Image halo;
    private Image radar;
    private Image sweep;
    private Image icon;
    private float time = 0f;

    public AlphaUltimateButton() {
        super();
        visible = false;
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        // 2026-12-29：由内到外叠放——淡蓝色透明雷达底盘、顺时针扫描拖尾、图标，最后光环套在最外沿自转
        radar = new Image("alpha_ult_radar.png");
        add(radar);
        sweep = new Image("alpha_ult_radar_sweep.png");
        add(sweep);
        icon = new Image(Assets.ALPHA_ULT_ICON);
        add(icon);
        halo = new Image("alpha_ult_ring.png");
        add(halo);
    }

    @Override
    protected void layout() {
        super.layout();
        center(halo, HALO_SIZE);
        center(radar, ORB_SIZE);
        center(sweep, ORB_SIZE);
        center(icon, ICON_SIZE);
    }

    private void center(Image img, float size) {
        // 2026-12-29：origin 设为贴图中心，旋转/缩放都以按钮中心为轴，修复此前围绕左上角乱转的问题
        float s = size / Math.max(1f, img.width);
        img.origin.set(img.width / 2f, img.height / 2f);
        img.scale.set(s);
        img.x = x + width / 2f - img.width / 2f;
        img.y = y + height / 2f - img.height / 2f;
    }

    @Override
    public void update() {
        super.update();
        if (!visible) return;
        time += Game.elapsed;
        // 2026-12-29：光环绕自身中心顺时针自转（正角度在屏幕坐标下为顺时针）
        halo.angle = time * 55f;
        halo.alpha(0.80f + 0.20f * (float) Math.abs(Math.sin(time * 4f)));
        center(halo, HALO_SIZE * (1f + 0.03f * (float) Math.sin(time * 4f)));
        // 淡蓝色透明雷达底盘固定，扫描扇形每 4 秒一圈顺时针旋转，路径留下渐淡蓝色拖尾
        radar.angle = 0f;
        center(radar, ORB_SIZE);
        sweep.angle = time * 90f;
        center(sweep, ORB_SIZE);
        // 英雄未就绪（正在行动/演出中）时图标稍微变暗；active 由 GameScene.update 统一控制，避免自锁
        Hero hero = Dungeon.hero;
        boolean usable = hero != null && hero.ready && !AlphaUltimateFx.isPlaying();
        float baseAlpha = 0.82f + 0.18f * (float) Math.abs(Math.sin(time * 4f));
        icon.alpha(usable ? baseAlpha : baseAlpha * 0.5f);
    }

    @Override
    protected void onPointerDown() {
        Sample.INSTANCE.play(Assets.SND_CLICK);
    }

    @Override
    protected void onClick() {
        Hero hero = Dungeon.hero;
        if (hero == null || !hero.isAlive() || !hero.ready) return;
        if (hero.heroClass != HeroClass.WARRIOR || !hero.ultReady()) return;
        if (AlphaUltimateFx.isPlaying()) return;
        if (Dungeon.level == null || hero.sprite == null) return;

        float cost = hero.ultEnergyCost();
        if (!hero.spendUltEnergy()) return;
        hero.busy();
        // 2026-12-29：设置「大招 CG」开 = 方案 B（开场 CG→其他特效）；关 = 方案 A（纯场内像素次元斩）。
        // 演出结束结算 1 回合。
        boolean useCg = SPDSettings.alphaUltCg();
        boolean started = useCg
                ? AlphaUltimateFx.playB(() -> hero.spendAndNext(1f))
                : AlphaUltimateFx.playA(() -> hero.spendAndNext(1f));
        if (!started) {
            hero.energy = Math.min((float) Hero.MAX_ENERGY, hero.energy + cost);
            hero.ready = true;
            return;
        }
        // 用户 2026-12-29：库莉珂 4 件套——释放大招时 +15% 额外伤害 10 回合 + 霸体/20% 减伤 5 回合（刷新）
        KurikoSet.onUltReleased(hero);
    }
}
