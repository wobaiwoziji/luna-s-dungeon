package studio.baka.satoripixeldungeon.windows;

import com.watabou.glwrap.Texture;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Button;
import studio.baka.satoripixeldungeon.items.Memory;
import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;

/**
 * 意识「高清大图」查看窗（用户 2026-12-28）。
 *
 * <p>入口：背包里单击意识卡片打开 {@link WndItem}（或地面 {@link WndInfoItem}）后，
 * 单击窗口上方的卡片信息区 → 弹出本窗口。这里显示用户参考图的原始分辨率立绘
 * （裁掉透明边，asset 为 patton_art_1..3.png），按屏幕可用高度等比缩放到最大
 * MAX_W × MAX_H，而不是 16×16 的像素卡片；单击任意处 / 返回键关闭。
 *
 * 2026-12-29：MAX_W/MAX_H 再按屏幕可用宽高夹取，手机竖屏不再左右溢出。
 */
public class WndMemoryArt extends Window {

    private static final float MAX_W = 144f;
    private static final float MAX_H = 104f;
    private static final float GAP = 3f;
    private static final float MARGIN = 4f;

    public WndMemoryArt(Memory memory) {
        super();

        // 2026-12-29：宽度/高度按屏幕夹取，避免手机竖屏（逻辑宽 135）时大图窗口左右溢出
        float maxW = Math.min(MAX_W, WindowFit.maxWidth() - MARGIN * 2f);
        float maxH = Math.min(MAX_H, WindowFit.maxHeight() - MARGIN * 2f - 24f);

        String asset = memory.artAsset();
        Image art = null;
        float artW = 0f;
        float artH = 0f;
        if (asset != null) {
            art = new Image(asset);
            // 立绘不是像素画，用线性过滤避免缩小后出现锯齿/块状
            art.texture.filter(Texture.LINEAR, Texture.LINEAR);
            float scale = Math.min(maxW / art.width, maxH / art.height);
            scale = Math.min(scale, 1f);
            art.scale.set(scale);
            artW = art.width * scale;
            artH = art.height * scale;
        }

        RenderedTextBlock title = PixelScene.renderTextBlock(memory.name() + " · 高清大图", 8);
        title.hardlight(TITLE_COLOR);
        RenderedTextBlock hint = PixelScene.renderTextBlock("单击任意处关闭", 6);
        hint.hardlight(SHPX_COLOR);

        int width = (int) Math.ceil(Math.min(WindowFit.maxWidth(),
                Math.max(100f, Math.max(artW, Math.max(title.width(), hint.width()))) + MARGIN * 2));
        float y = MARGIN;

        if (art != null) {
            art.x = (width - artW) / 2f;
            art.y = y;
            PixelScene.align(art);
            add(art);
            y += artH + GAP;
        }

        title.setPos((width - title.width()) / 2f, y);
        add(title);
        y += title.height() + 1f;

        hint.setPos((width - hint.width()) / 2f, y);
        add(hint);
        y += hint.height() + MARGIN;

        resize(width, (int) Math.ceil(y));

        // 单击窗口任意位置关闭（放在最上层，盖住文字/立绘）
        Button close = new Button() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        close.setRect(0f, 0f, width, height);
        add(close);
    }
}
