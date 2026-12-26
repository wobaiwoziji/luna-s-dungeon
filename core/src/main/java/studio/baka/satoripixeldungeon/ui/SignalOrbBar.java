package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Button;
import com.watabou.noosa.ui.Component;
import studio.baka.satoripixeldungeon.Dungeon;
import studio.baka.satoripixeldungeon.actors.buffs.SignalBoost;
import studio.baka.satoripixeldungeon.actors.hero.HeroClass;
import studio.baka.satoripixeldungeon.actors.hero.SignalOrbs;

/**
 * Alpha's signal orb row, drawn right above the toolbar and right-aligned.
 * Shows at most the newest 12 orbs (rightmost); a complete group of 3 same-colour orbs
 * (counted right-to-left, adjacency not required) is separated from other orbs/groups by a
 * small white dot.
 */
public class SignalOrbBar extends Component {

    public static final int HEIGHT = 18;

    private static final int ORB = 14;
    private static final int GAP = 1;
    private static final int DOT_W = 5;
    private static final int RIGHT_MARGIN = 3;
    private static final int MAX = SignalOrbs.MAX_VISIBLE;

    private OrbButton[] orbs;
    private Image[] dots;
    private int lastRevision = -1;
    private int lastCount = -1;

    public static boolean isActiveHero() {
        return Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.WARRIOR;
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        orbs = new OrbButton[MAX];
        for (int i = 0; i < MAX; i++) {
            orbs[i] = new OrbButton();
            orbs[i].visible = false;
            add(orbs[i]);
        }
        dots = new Image[MAX];
        for (int i = 0; i < MAX; i++) {
            dots[i] = new Image("signal_orbs.png");
            dots[i].frame(42, 0, 2, 2);
            dots[i].visible = false;
            add(dots[i]);
        }
    }

    @Override
    public void update() {
        super.update();
        boolean alpha = isActiveHero() && Dungeon.hero.isAlive();
        visible = alpha;
        if (!alpha) {
            for (int i = 0; i < MAX; i++) {
                orbs[i].visible = false;
                dots[i].visible = false;
            }
            return;
        }
        if (SignalOrbs.revision() != lastRevision) {
            refresh();
        }
    }

    public void refresh() {
        lastRevision = SignalOrbs.revision();
        int n = SignalOrbs.size();
        boolean gained = lastCount >= 0 && n > lastCount;
        lastCount = n;

        int start = Math.max(0, n - SignalOrbs.MAX_VISIBLE);
        int count = n - start;
        int[] group = SignalOrbs.groups();

        float totalW = 0f;
        for (int k = 0; k < count; k++) {
            totalW += ORB;
            if (k < count - 1) totalW += needsDot(group, start + k, start + k + 1) ? DOT_W : GAP;
        }
        float curX = Math.round(x + width - RIGHT_MARGIN - totalW);
        float curY = Math.round(y + (HEIGHT - ORB) / 2f);

        for (int k = 0; k < MAX; k++) {
            if (k < count) {
                int idx = start + k;
                OrbButton b = orbs[k];
                b.setOrb(idx, SignalOrbs.colorAt(idx), gained && k == count - 1);
                b.setSize(ORB, ORB);
                b.setPos(Math.round(curX), curY);
                b.visible = true;
                curX += ORB;
                if (k < count - 1) {
                    boolean dot = needsDot(group, idx, idx + 1);
                    if (dot) {
                        Image d = dots[k];
                        d.x = Math.round(curX + (DOT_W - d.width) / 2f);
                        d.y = Math.round(curY + (ORB - d.height) / 2f);
                        d.visible = true;
                    } else {
                        dots[k].visible = false;
                    }
                    curX += dot ? DOT_W : GAP;
                }
            } else {
                orbs[k].visible = false;
            }
            if (k >= count - 1) dots[k].visible = false;
        }
    }

    private static boolean needsDot(int[] group, int a, int b) {
        // a white dot separates a group from any other orb / another group
        return group[a] != group[b] && (group[a] != -1 || group[b] != -1);
    }

    private class OrbButton extends Button {

        private Image icon;
        private int orbIndex = -1;
        private float pulse = 0f;

        @Override
        protected void createChildren() {
            super.createChildren();
            icon = new Image("signal_orbs.png");
            icon.frame(0, 0, ORB, ORB);
            icon.origin.set(ORB / 2f, ORB / 2f);
            add(icon);
        }

        @Override
        protected void layout() {
            super.layout();
            if (icon != null) {
                icon.x = x;
                icon.y = y;
            }
        }

        void setOrb(int index, int color, boolean newOrb) {
            orbIndex = index;
            icon.frame(color * ORB, 0, ORB, ORB);
            if (newOrb) pulse = 0.16f;
        }

        @Override
        public void update() {
            super.update();
            if (pulse > 0f) {
                pulse -= Game.elapsed;
                float s = pulse > 0f ? 1f + 0.35f * (pulse / 0.16f) : 1f;
                icon.scale.set(s);
            }
        }

        @Override
        protected void onPointerDown() {
            icon.brightness(1.5f);
        }

        @Override
        protected void onPointerUp() {
            icon.resetColor();
        }

        @Override
        protected void onClick() {
            if (orbIndex < 0 || orbIndex >= SignalOrbs.size()) return;
            int color = SignalOrbs.colorAt(orbIndex);
            int consumed = SignalOrbs.consumeAt(orbIndex);
            if (color == SignalOrbs.BLUE) SignalBoost.activate(Dungeon.hero, consumed);
            refresh();
        }
    }
}
