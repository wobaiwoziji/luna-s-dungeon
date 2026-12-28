package studio.baka.satoripixeldungeon.ui;

import studio.baka.satoripixeldungeon.scenes.PixelScene;

/**
 * 2026-12-29：小屏适配工具。
 *
 * <p>PixelScene 的手机竖屏最小逻辑宽度只有 135（横屏最小高度 160），很多窗口写死 150 宽或
 * 不限高会在小屏/横屏超出画面。这里统一按当前 uiCamera 的逻辑尺寸夹取窗口宽高，并把
 * 超高的文本块包进 {@link ScrollPane} 上下滚动。
 */
public final class WindowFit {

    private WindowFit() {}

    public static float uiWidth() {
        return PixelScene.uiCamera != null ? PixelScene.uiCamera.width : 400f;
    }

    public static float uiHeight() {
        return PixelScene.uiCamera != null ? PixelScene.uiCamera.height : 240f;
    }

    /** 窗口最大可用宽度（左右各留 4 的逻辑像素边框）。 */
    public static float maxWidth() {
        return Math.max(60f, uiWidth() - 8f);
    }

    /** 窗口最大可用高度（上下各留 4 的逻辑像素边框）。 */
    public static float maxHeight() {
        return Math.max(60f, uiHeight() - 8f);
    }

    public static int width(int desired) {
        return (int) Math.min(desired, maxWidth());
    }

    public static int height(int desired) {
        return (int) Math.min(desired, maxHeight());
    }
}
