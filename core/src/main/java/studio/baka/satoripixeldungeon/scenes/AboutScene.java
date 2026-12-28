package studio.baka.satoripixeldungeon.scenes;

import studio.baka.satoripixeldungeon.Badges;
import studio.baka.satoripixeldungeon.SPDSettings;
import studio.baka.satoripixeldungeon.SatoriPixelDungeon;
import studio.baka.satoripixeldungeon.windows.WndDevPassword;
import studio.baka.satoripixeldungeon.windows.WndMessage;
import studio.baka.satoripixeldungeon.effects.Flare;
import studio.baka.satoripixeldungeon.ui.*;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;

public class AboutScene extends PixelScene {

    private static final String TTL_SPD = "Luna's Pixel Dungeon v0.1";

    private static final String TXT_SPD =
            "《露娜的地牢》\n" +
            "《战双帕弥什》主题像素地牢同人 Mod\n" +
            "基于 BBleae 的 Satori's Pixel Dungeon 1.7.4 改造\n" +
            "角色、武器、美术、音乐与文本改动\n" +
            "开发交流群：1091767355";

    private static final String LNK_SPD = "github.com/wobaiwoziji/luna-s-dungeon";

    private static final String TITLE_ORIGIN = "Satori's Pixel Dungeon";

    private static final String DESC_ORIGIN =
            "Code & Graphics: Tomnycui / BBleae\n" +
            "Shattered Pixel Dungeon: Evan\n" +
            "Pixel Dungeon: Watabou";

    private static final String LINK_ORIGIN = "github.com/BBleae/satori-pixel-dungeon";

    @Override
    public void create() {
        super.create();

        final float colWidth = Camera.main.width / (SPDSettings.landscape() ? 2 : 1);
        final float colTop = (Camera.main.height / 2) - (SPDSettings.landscape() ? 30 : 90);
        final float wataOffset = SPDSettings.landscape() ? colWidth : 0;

        // Alpha's small illustration with the original heart speech bubble kept beside her
        Image spd = new Image("about_alpha.png");
        spd.x = (colWidth - spd.width()) / 2;
        spd.y = colTop;
        align(spd);
        add(spd);

        new Flare(7, 64).color(0x225511, true).show(spd, 0).angularSpeed = +20;

        RenderedTextBlock titleOrigin = renderTextBlock(TTL_SPD, 8);
        titleOrigin.hardlight(Window.SHPX_COLOR);
        add(titleOrigin);

        titleOrigin.setPos(
                (colWidth - titleOrigin.width()) / 2,
                spd.y + spd.height + 5
        );
        align(titleOrigin);

        RenderedTextBlock descOrigin = renderTextBlock(TXT_SPD, 8);
        descOrigin.maxWidth((int) Math.min(colWidth, 120));
        add(descOrigin);

        descOrigin.setPos((colWidth - descOrigin.width()) / 2, titleOrigin.bottom() + 12);
        align(descOrigin);

        RenderedTextBlock linkOrigin = renderTextBlock(LNK_SPD, 8);
        linkOrigin.maxWidth(descOrigin.maxWidth());
        linkOrigin.hardlight(Window.SHPX_COLOR);
        add(linkOrigin);

        linkOrigin.setPos((colWidth - linkOrigin.width()) / 2, descOrigin.bottom() + 6);
        align(linkOrigin);

        PointerArea hotAreaOrigin = new PointerArea(linkOrigin.left(), linkOrigin.top(), linkOrigin.width(), linkOrigin.height()) {
            @Override
            protected void onClick(PointerEvent event) {
            }
        };
        add(hotAreaOrigin);

        Image iconOrigin = Icons.SHPX.get();
        iconOrigin.x = wataOffset + (colWidth - iconOrigin.width()) / 2;
        iconOrigin.y = SPDSettings.landscape() ?
                colTop :
                linkOrigin.top() + iconOrigin.height + 20;
        align(iconOrigin);
        add(iconOrigin);

        new Flare(7, 64).color(0x112233, true).show(iconOrigin, 0).angularSpeed = +20;

        RenderedTextBlock wataTitle = renderTextBlock(TITLE_ORIGIN, 8);
        wataTitle.hardlight(Window.TITLE_COLOR);
        add(wataTitle);

        wataTitle.setPos(
                wataOffset + (colWidth - wataTitle.width()) / 2,
                iconOrigin.y + iconOrigin.height + 11
        );
        align(wataTitle);

        RenderedTextBlock wataText = renderTextBlock(DESC_ORIGIN, 8);
        wataText.maxWidth((int) Math.min(colWidth, 120));
        wataText.setHightlighting(false); //underscore in cube_code
        add(wataText);

        wataText.setPos(wataOffset + (colWidth - wataText.width()) / 2, wataTitle.bottom() + 12);
        align(wataText);

        RenderedTextBlock wataLink = renderTextBlock(LINK_ORIGIN, 8);
        wataLink.maxWidth((int) Math.min(colWidth, 120));
        wataLink.hardlight(Window.TITLE_COLOR);
        add(wataLink);

        wataLink.setPos(wataOffset + (colWidth - wataLink.width()) / 2, wataText.bottom() + 6);
        align(wataLink);

        PointerArea hotArea = new PointerArea(wataLink.left(), wataLink.top(), wataLink.width(), wataLink.height()) {
            @Override
            protected void onClick(PointerEvent event) {
                //DeviceCompat.openURI( "https://" + LNK_WATA );
            }
        };
        add(hotArea);


        FoliaTitleBackground bg = new FoliaTitleBackground();
        bg.setSize(Camera.main.width, Camera.main.height);
        addToBack(bg);

        ExitButton btnExit = new ExitButton();
        btnExit.setPos(Camera.main.width - btnExit.width(), 0);
        add(btnExit);

        // 2026-12-29：关于页开发者入口——密码 114514，作弊直接解锁全部角色（不影响游戏内 1919810 调试密码）
        RedButton btnDev = new RedButton("开发者入口", 7) {
            @Override
            protected void onClick() {
                AboutScene.this.add(new WndDevPassword("开发者入口", WndDevPassword.MENU_PASSWORD, () -> {
                    Badges.unlockCharacters();
                    AboutScene.this.add(new WndMessage("已解锁全部角色（进入地牢时可选择全部角色）。"));
                }));
            }
        };
        btnDev.setRect(4f, Camera.main.height - 21f, 58f, 16f);
        add(btnDev);

        fadeIn();
    }

    @Override
    protected void onBackPressed() {
        SatoriPixelDungeon.switchNoFade(TitleScene.class);
    }
}
