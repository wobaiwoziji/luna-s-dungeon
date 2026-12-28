package studio.baka.satoripixeldungeon.windows;

import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.ui.RedButton;
import studio.baka.satoripixeldungeon.ui.RenderedTextBlock;
import studio.baka.satoripixeldungeon.ui.Window;
import studio.baka.satoripixeldungeon.ui.WindowFit;
import studio.baka.satoripixeldungeon.utils.DebugCheats;
import studio.baka.satoripixeldungeon.utils.GLog;

/**
 * 开发者模式密码输入窗口（用户 2026-12-28）。
 *
 * <p>2026-12-29：本窗口同时用于两处开发者入口：
 * <ul>
 *   <li>游戏内暂停菜单「开发者模式」：密码 <b>1919810</b>（{@link #GAME_PASSWORD}），成功后
 *       {@link DebugCheats#enabled}=true，游戏左上角出现调试修改器齿轮；</li>
 *   <li>主菜单「关于」页「开发者入口」：密码 <b>114514</b>（{@link #MENU_PASSWORD}），成功后
 *       {@code Badges.unlockCharacters()} 直接解锁全部角色。</li>
 * </ul>
 * 输入内容用 * 掩码显示；按键：1-9、0、退格、清除、确定；错误会提示并清空输入。
 *
 * 2026-12-29：宽度按屏幕夹取；按键宽度随窗口宽度自适应。
 */
public class WndDevPassword extends Window {

    /** 游戏内开发者模式密码（用户 2026-12-29 指定：1919810）。 */
    public static final String GAME_PASSWORD = "1919810";
    /** 主菜单/关于页解锁角色作弊密码（用户 2026-12-29 指定：114514）。 */
    public static final String MENU_PASSWORD = "114514";
    /** 兼容旧字段：游戏内密码。 */
    public static final String PASSWORD = GAME_PASSWORD;

    private final String titleText;
    private final String password;
    private final Runnable onSuccess;

    private static final int WIDTH = 110;
    private static final float GAP = 2f;
    private static final float KEY_H = 16f;

    private final StringBuilder input = new StringBuilder();
    private RenderedTextBlock display;

    /** 游戏内暂停菜单用：密码 1919810，成功后开启 DebugCheats.enabled。 */
    public WndDevPassword() {
        this("开发者模式", GAME_PASSWORD, () -> {
            DebugCheats.enabled = true;
            GLog.p("开发者模式已开启，游戏界面左上角出现作弊按钮");
        });
    }

    /** 通用构造：关于页开发者入口等自定义入口使用（titleText/password/onSuccess）。 */
    public WndDevPassword(String titleText, String password, Runnable onSuccess) {
        super();
        this.titleText = titleText;
        this.password = password;
        this.onSuccess = onSuccess;

        int width = WindowFit.width(WIDTH);
        RenderedTextBlock title = PixelScene.renderTextBlock(titleText, 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((width - title.width()) / 2f, 2f);
        add(title);

        RenderedTextBlock tip = PixelScene.renderTextBlock("请输入密码", 6);
        tip.setPos((width - tip.width()) / 2f, title.bottom() + 2f);
        add(tip);

        display = PixelScene.renderTextBlock(7);
        display.setPos(2f, tip.bottom() + 3f);
        display.maxWidth(width - 4);
        add(display);

        float pos = display.bottom() + 4f;
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "清除", "0", "退格"};
        float keyW = (width - GAP * 4f) / 3f;
        for (int i = 0; i < keys.length; i++) {
            final String k = keys[i];
            RedButton b = new RedButton(k, 8) {
                @Override
                protected void onClick() {
                    press(k);
                }
            };
            int col = i % 3;
            int row = i / 3;
            b.setRect(col * (keyW + GAP), pos + row * (KEY_H + GAP), keyW, KEY_H);
            add(b);
        }
        pos += 4 * (KEY_H + GAP);

        RedButton ok = new RedButton("确定", 8) {
            @Override
            protected void onClick() {
                submit();
            }
        };
        ok.setRect(0f, pos, width, KEY_H + 2f);
        add(ok);
        pos += KEY_H + 2f + 3f;

        updateDisplay();
        resize(width, (int) Math.ceil(pos));
    }

    private void press(String k) {
        if ("清除".equals(k)) {
            input.setLength(0);
        } else if ("退格".equals(k)) {
            if (input.length() > 0) input.setLength(input.length() - 1);
        } else {
            // 密码最多 20 位，超出不再输入
            if (input.length() < 20) input.append(k);
        }
        updateDisplay();
    }

    private void submit() {
        if (password.equals(input.toString())) {
            hide();
            if (onSuccess != null) onSuccess.run();
        } else {
            GLog.w("密码错误");
            input.setLength(0);
            updateDisplay();
        }
    }

    private void updateDisplay() {
        if (display == null) return;
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < input.length(); i++) shown.append('*');
        if (shown.length() == 0) shown.append('_');
        display.text(shown.toString());
    }
}
