package studio.baka.satoripixeldungeon.actors.hero;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Alpha's signal orbs (red / blue / yellow), gained at random on every landed hit.
 *
 * <p>Stored left -> right with the newest orb appended at the right end; the row is anchored to
 * the right edge, so as orbs pile up the row grows right-to-left. At most {@link #MAX_ORBS} are
 * stored and at most {@link #MAX_VISIBLE} (the newest / rightmost ones) are rendered.
 *
 * <p>Groups are read right-to-left: every 3 orbs of the same colour form one signal group
 * (they do not need to be adjacent; a group of 3 plus the next 3 same-colour orbs become two
 * groups). Clicking an orb inside a group consumes the whole triple; clicking any other orb
 * consumes just that orb. After removal the remaining orbs compact toward the right.
 */
public class SignalOrbs {

    public static final int RED = 0;
    public static final int BLUE = 1;
    public static final int YELLOW = 2;

    public static final int MAX_ORBS = 20;
    public static final int MAX_VISIBLE = 12;

    private static final String KEY = "signal_orbs";

    private static final ArrayList<Integer> ORBS = new ArrayList<>();
    private static int revision = 0;

    public static int size() {
        return ORBS.size();
    }

    public static int colorAt(int index) {
        return ORBS.get(index);
    }

    public static int revision() {
        return revision;
    }

    public static void reset() {
        ORBS.clear();
        revision++;
    }

    /** Adds one random-colour orb at the right end; returns its colour, or -1 when full. */
    public static int gainRandom() {
        if (ORBS.size() >= MAX_ORBS) return -1;
        int color = Random.Int(3);
        ORBS.add(color);
        revision++;
        return color;
    }

    public static void gain(int color) {
        if (ORBS.size() >= MAX_ORBS) return;
        ORBS.add(Math.max(RED, Math.min(YELLOW, color)));
        revision++;
    }

    /**
     * Group id for each stored orb (left -> right), or -1 when the orb is not part of a complete
     * triple. "Same" means the same colour: scanning right-to-left, every 3 orbs of one colour
     * form a group (they need not be adjacent); the rightmost 3 of that colour go first, then
     * the next 3, and so on. 6 same-colour orbs therefore yield two groups of 3.
     */
    public static int[] groups() {
        int n = ORBS.size();
        int[] group = new int[n];
        Arrays.fill(group, -1);
        int[][] pending = new int[3][2];
        int[] count = new int[3];
        int gid = 0;
        for (int i = n - 1; i >= 0; i--) {
            int color = ORBS.get(i);
            if (count[color] < 2) {
                pending[color][count[color]++] = i;
            } else {
                group[pending[color][0]] = group[pending[color][1]] = group[i] = gid++;
                count[color] = 0;
            }
        }
        return group;
    }

    /**
     * Click on the orb at list index. A grouped orb removes its whole triple (3). An ungrouped
     * blue orb removes every ungrouped blue orb (1 or 2), so a single click can consume 1/2/3
     * blue orbs; any other ungrouped orb removes just itself.
     *
     * @return number of orbs removed (0 for an invalid index)
     */
    public static int consumeAt(int index) {
        if (index < 0 || index >= ORBS.size()) return 0;
        int color = ORBS.get(index);
        int[] group = groups();
        if (group[index] != -1) {
            int gid = group[index];
            int removed = 0;
            for (int k = ORBS.size() - 1; k >= 0; k--) {
                if (group[k] == gid) {
                    ORBS.remove(k);
                    removed++;
                }
            }
            revision++;
            return removed;
        }
        if (color == BLUE) {
            int removed = 0;
            for (int k = ORBS.size() - 1; k >= 0; k--) {
                if (group[k] == -1 && ORBS.get(k) == BLUE) {
                    ORBS.remove(k);
                    removed++;
                }
            }
            revision++;
            return removed;
        }
        ORBS.remove(index);
        revision++;
        return 1;
    }

    public static void store(Bundle bundle) {
        int[] arr = new int[ORBS.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = ORBS.get(i);
        bundle.put(KEY, arr);
    }

    public static void restore(Bundle bundle) {
        ORBS.clear();
        int[] arr = bundle.getIntArray(KEY);
        if (arr != null) {
            for (int v : arr) {
                if (v >= RED && v <= YELLOW && ORBS.size() < MAX_ORBS) ORBS.add(v);
            }
        }
        revision++;
    }
}
