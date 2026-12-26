package studio.baka.satoripixeldungeon.ui.changelist;

import studio.baka.satoripixeldungeon.ui.Icons;
import studio.baka.satoripixeldungeon.ui.Window;

import java.util.ArrayList;

/**
 * Changelog for Luna's Pixel Dungeon. The upstream Satori changelog history is intentionally
 * not included; this list starts from the first Luna release.
 */
public class vLuna_1_Changes {

    public static void addAllChanges(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("Luna's Pixel Dungeon", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = new ChangeInfo("v1.7.4-luna.1", false, null);
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes.addButton(new ChangeButton(Icons.get(Icons.PREFS), "首个版本",
                "_-_以《战双帕弥什》为主题的《露娜的地牢》首个版本\n" +
                "_-_软件标题更新为 Luna's Pixel Dungeon\n" +
                "_-_可选角色：阿尔法、罗兰、拉弥亚、露娜、灰鸦指挥官，选人界面文本重写\n" +
                "_-_角色立绘、头像、标题封面与桌面图标更新\n" +
                "_-_新增武器攻击特效：阿尔法柴刀、罗兰链刃与枪械、拉弥亚长矛（八方向突刺）、露娜环刃\n" +
                "_-_露娜环刃在目标处旋转并拆分为上下两层，形成敌人位于环中的效果\n" +
                "_-_角色、影子、草地与墙壁的显示层级调整，武器可显示在墙壁之上\n" +
                "_-_修复进入地牢时的崩溃与快捷栏占位符报错\n" +
                "_-_更新日志从本版本开始重新记录"));
    }
}
