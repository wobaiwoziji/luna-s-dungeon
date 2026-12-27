package studio.baka.satoripixeldungeon.levels.features;

import studio.baka.satoripixeldungeon.Assets;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.Actor;
import studio.baka.satoripixeldungeon.actors.Char;
import studio.baka.satoripixeldungeon.levels.Level;
import studio.baka.satoripixeldungeon.levels.Terrain;
import studio.baka.satoripixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;

public class Door {

    public static void enter(int pos) {
        // 开门后总是重新计算视野并刷新怪物可见性（Dungeon.observe -> GameScene.afterObserve 会把
        // heroFOV 内的 mob.sprite.visible 置 true）。原来只有门格已在旧 heroFOV 里才 observe：
        // 英雄躲在关着的门后面、敌人把门打开时，旧 heroFOV 里没有门后区域 → 不刷新 FOV，
        // 再加上消耗信号球不占回合（Hero.act 不会跑），开门后的敌人一直不显示。
        boolean wasSeen = Dungeon.level.heroFOV[pos];
        Level.set(pos, Terrain.OPEN_DOOR);
        GameScene.updateMap(pos);

        Dungeon.observe();
        if (wasSeen || Dungeon.level.heroFOV[pos]) {
            Sample.INSTANCE.play(Assets.SND_OPEN);
        }
    }

    public static void leave(int pos) {
        int chars = 0;

        for (Char ch : Actor.chars()) {
            if (ch.pos == pos) chars++;
        }

        //door does not shut if anything else is also on it
        if (Dungeon.level.heaps.get(pos) == null && chars <= 1) {
            Level.set(pos, Terrain.DOOR);
            GameScene.updateMap(pos);
            if (Dungeon.level.heroFOV[pos])
                Dungeon.observe();
        }
    }
}
