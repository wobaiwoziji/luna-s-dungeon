package studio.baka.satoripixeldungeon.utils;

/**
 * 调试修改器的全局开关（用户 2026-12-28：方便快速检验/调试）。
 *
 * <p>窗口在 {@code windows.WndDebugCheats}（游戏内左上角状态栏下方齿轮按钮打开）：
 * 调楼层、调金币、锁血挂、一击必杀、回满血、获得红樱/近战武器、给/清空信号球等。
 *
 * <p>这里的开关是运行时静态变量（不存档）：
 * <ul>
 *   <li>{@link #godMode} 锁血：{@code Hero.damage} 开头直接回满血并 return，不扣血；</li>
 *   <li>{@link #oneHitKill} 一击必杀：{@code Char.damage} 中，英雄对 ENEMY 造成的任何伤害直接改为致命
 *       （{@code HP + 1000}），方便测试红/黄/蓝/剑意球的伤害与受击反馈。</li>
 * </ul>
 */
public class DebugCheats {

    /** 开发者模式是否已通过密码开启（用户 2026-12-28：暂停菜单→开发者模式→输入密码 1145141919810 后为 true，
     *  游戏界面才显示左上角作弊（调试修改器）按钮；运行时静态变量，重启应用后需重新输入密码）。 */
    public static boolean enabled = false;

    /**
     * 新开一局游戏时调用（Dungeon.init）：用户要求每次新开游戏都要重新在暂停菜单→开发者模式输入一次密码，
     * 因此清空 enabled（作弊按钮隐藏）并同时关闭锁血/一击必杀开关。
     */
    public static void resetForNewGame() {
        enabled = false;
        godMode = false;
        oneHitKill = false;
    }

    /** 锁血挂：开启后英雄不受伤（受击时直接满血）。 */
    public static boolean godMode = false;

    /** 一击必杀：英雄对敌人造成的任意伤害都直接致死。 */
    public static boolean oneHitKill = false;
}
