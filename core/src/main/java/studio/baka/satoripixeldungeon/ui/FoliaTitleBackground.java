package studio.baka.satoripixeldungeon.ui;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

/**
 * Folia-style title-screen background ("流光" lyrics visual with no lyrics):
 * a zoomed-in, softly blurred and hazy Luna illustration that slowly zooms, sways and drifts,
 * covered by a milky translucent veil plus thin vertical light lines drifting down the screen
 * like glimmers of memory.
 */
public class FoliaTitleBackground extends Component {

    private static final int LINE_COUNT = 26;

    private Image cover;
    private Image veil;

    // NOTE: Component's constructor calls createChildren() before subclass field initializers run,
    // so these arrays must be allocated inside createChildren().
    private ColorBlock[] lines;
    private float[] lineX;
    private float[] lineY;
    private float[] lineLen;
    private float[] lineSpeed;
    private float[] linePhase;
    private float[] lineAlpha;
    private float[] lineWidth;

    private float time;

    @Override
    protected void createChildren() {
        lines = new ColorBlock[LINE_COUNT];
        lineX = new float[LINE_COUNT];
        lineY = new float[LINE_COUNT];
        lineLen = new float[LINE_COUNT];
        lineSpeed = new float[LINE_COUNT];
        linePhase = new float[LINE_COUNT];
        lineAlpha = new float[LINE_COUNT];
        lineWidth = new float[LINE_COUNT];
        cover = new Image("title_bg_luna.png");
        cover.origin.set(cover.width / 2f, cover.height / 2f);
        add(cover);

        veil = new Image("title_bg_veil.png");
        add(veil);

        for (int i = 0; i < LINE_COUNT; i++) {
            // grey-black streaks (like shadows / memory glimmers) instead of bright white ones
            int grey = 0xFF2E3036;
            lines[i] = new ColorBlock(1, 1, grey);
            add(lines[i]);
            lineX[i] = Random.Float();
            lineY[i] = Random.Float();
            lineLen[i] = Random.Float(24f, 170f);
            lineSpeed[i] = Random.Float(4f, 16f) * (Random.Int(4) == 0 ? -0.6f : 1f);
            linePhase[i] = Random.Float(0f, 6.28f);
            lineAlpha[i] = Random.Float(0.18f, 0.55f);
            lineWidth[i] = Random.Float() < 0.75f ? 1f : 2f;
        }
        time = Random.Float(0f, 100f);
    }

    @Override
    protected void layout() {
        super.layout();
        veil.x = x;
        veil.y = y;
        // Image.scale multiplies the texture size, so convert the target size to scale factors
        veil.scale.set(width / veil.width, height / veil.height);
        // start lines distributed across the current size
        for (int i = 0; i < LINE_COUNT; i++) {
            lineY[i] = Random.Float(0f, height + lineLen[i]);
        }
    }

    @Override
    public void update() {
        super.update();
        time += Game.elapsed;

        // slow Ken-Burns zoom + gentle sway/drift + a tiny rotation wobble
        // subtle amplitude as before, but a faster rhythm so the sway is clearly noticeable
        float baseScale = Math.max(width / cover.width, height / cover.height) * 1.32f;
        float zoom = 1f + 0.055f * (float) Math.sin(time * 0.30f) + 0.03f * (float) Math.sin(time * 0.17f + 1.3f);
        float dx = 14f * (float) Math.sin(time * 0.26f) + 8f * (float) Math.sin(time * 0.13f + 0.7f);
        float dy = 10f * (float) Math.cos(time * 0.21f) + 5f * (float) Math.sin(time * 0.10f + 2.1f);
        cover.scale.set(baseScale * zoom, baseScale * zoom);
        cover.x = x + width / 2f + dx - cover.width / 2f;
        cover.y = y + height / 2f + dy - cover.height / 2f;
        cover.angle = 1.8f * (float) Math.sin(time * 0.15f);

        // thin vertical light streaks drifting down (or up) and slowly breathing in opacity
        float h = height;
        for (int i = 0; i < LINE_COUNT; i++) {
            float len = lineLen[i] * (0.75f + 0.25f * (float) Math.sin(time * 0.35f + linePhase[i]));
            float span = h + len;
            float yPos = (lineY[i] + time * lineSpeed[i]) % span;
            if (yPos < 0) yPos += span;
            float px = x + lineX[i] * width + 2f * (float) Math.sin(time * 0.23f + linePhase[i]);
            float py = y - len + yPos;
            ColorBlock line = lines[i];
            line.x = px;
            line.y = py;
            line.size(lineWidth[i], len);
            float a = lineAlpha[i] * (0.55f + 0.45f * (float) Math.sin(time * 0.8f + linePhase[i] * 1.7f));
            line.alpha(Math.max(0f, a));
        }
    }
}
