package sp;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class CheatScreen extends Screen {
    private static final String[] THEMES = {"Lava", "Eis", "Galaxie", "Blitz", "Matrix"};
    // dunkel, mittel, hell
    private static final int[][] COLORS = {
        {0x3A0500, 0xD83A00, 0xFFD23A}, {0x041A33, 0x1C86D1, 0xE0FAFF}, {0x0D0221, 0x6A1FB0, 0xFF7AD9},
        {0x0A0A18, 0x3B3FA8, 0xFFF76A}, {0x000A00, 0x0B6B1F, 0x6CFF7A}};
    private static int theme = 0;
    private int clicked = -1;
    private long clickTime;

    public CheatScreen() { super(Component.literal("SP Cheats")); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float d) {}

    private int left() { return width / 2 - 110; }
    private int top() { return height / 2 - 105; }
    private int buttonY(int i) { return top() + 30 + i * 28; }

    private static int mix(int a, int b, double f) {
        int r = 0;
        for (int sh = 0; sh <= 16; sh += 8) {
            int x = (a >> sh) & 255, y = (b >> sh) & 255;
            r |= (int) (x + (y - x) * f) << sh;
        }
        return r;
    }

    private static int color(double v, int alpha) {
        v = Math.max(0, Math.min(1, v));
        int[] c = COLORS[theme];
        int rgb = v < 0.6 ? mix(c[0], c[1], v / 0.6) : mix(c[1], c[2], (v - 0.6) / 0.4);
        return alpha << 24 | rgb;
    }

    // Fließender Effekt aus kleinen Quadraten
    private void plasma(GuiGraphics g, int x, int y, int w, int h, double t, double bright) {
        for (int i = 0; i < w; i += 4)
            for (int j = 0; j < h; j += 4) {
                double v = Math.sin((x + i) * 0.06 + t) + Math.sin((y + j) * 0.09 - t * 1.6)
                         + Math.sin((i + j) * 0.04 + t * 0.7);
                g.fill(x + i, y + j, Math.min(x + i + 4, x + w), Math.min(y + j + 4, y + h),
                        color((v + 3) / 6 * bright, 235));
            }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        double t = System.currentTimeMillis() % 100000 / 500.0;
        int l = left(), top = top();
        g.fill(0, 0, width, height, 0x90000000);
        plasma(g, l, top, 220, 212, t, 0.55);

        // Partikel: Funken steigen auf, Schnee und Matrix fallen
        for (int i = 0; i < 45; i++) {
            double p = (t * (0.08 + i % 5 * 0.02) + i * 0.137) % 1;
            if (theme == 0 || theme == 2) p = 1 - p;
            int px = l + (i * 53) % 216 + (int) (Math.sin(t + i) * 3) + 1;
            int py = top + (int) (p * 200);
            g.fill(px, py, px + 2, py + (theme == 4 ? 10 : 2), color(1, 200));
        }
        if (theme == 3 && (int) (t * 4) % 5 == 0) {
            int x = l + 20 + (int) (t * 97) % 180;
            for (int y = top; y < top + 212; y += 12) {
                x += ((y * 31 + (int) t) % 13) - 6;
                g.fill(x, y, x + 2, y + 12, 0xFFFFFFFF);
            }
        }
        g.drawCenteredString(font, "✦ SP CHEATS ✦", width / 2, top + 10, color(0.9 + Math.sin(t * 3) * 0.1, 255));

        String[] labels = {
            "Hitbox: " + (SpCheats.hitbox == 0 ? "AUS" : "+" + SpCheats.hitbox),
            "Mace-Spam: " + onOff(SpCheats.spam),
            "Auto-Stun-Slam: " + onOff(SpCheats.stunSlam),
            "Totem-Dummy: " + onOff(SpCheats.totem),
            "Obsidian-Box: " + (SpCheats.box == 0 ? "AUS" : SpCheats.box + "x" + SpCheats.box),
            "Effekt: " + THEMES[theme]};
        boolean[] on = {SpCheats.hitbox > 0, SpCheats.spam, SpCheats.stunSlam, SpCheats.totem, SpCheats.box > 0, true};

        for (int i = 0; i < 6; i++) {
            int x = l + 20, y = buttonY(i);
            boolean hover = mx >= x && mx < x + 180 && my >= y && my < y + 22;
            plasma(g, x - 2, y - 2, 184, 26, t * 3, hover ? 1 : 0.7); // glühender Rand
            if (on[i]) plasma(g, x, y, 180, 22, t * 2 + i, 0.75);
            else g.fill(x, y, x + 180, y + 22, 0xF0101010);
            long age = System.currentTimeMillis() - clickTime;
            if (i == clicked && age < 400) { // Spritzer beim Umschalten
                for (int k = 0; k < 20; k++) {
                    double a = k * Math.PI / 10, r = age / 8.0;
                    int sx = x + 90 + (int) (Math.cos(a) * r * 2.2), sy = y + 11 + (int) (Math.sin(a) * r);
                    g.fill(sx, sy, sx + 3, sy + 3, color(1, 255));
                }
            }
            g.drawCenteredString(font, labels[i], width / 2, y + 7, 0xFFFFFFFF);
        }
    }

    private static String onOff(boolean b) { return b ? "AN" : "AUS"; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 6; i++) {
            if (mx < left() + 20 || mx >= left() + 200 || my < buttonY(i) || my >= buttonY(i) + 22) continue;
            switch (i) {
                case 0 -> SpCheats.hitbox = SpCheats.hitbox == 0 ? 0.5f : SpCheats.hitbox < 1 ? 1f : 0f;
                case 1 -> SpCheats.spam = !SpCheats.spam;
                case 2 -> SpCheats.stunSlam = !SpCheats.stunSlam;
                case 3 -> SpCheats.totem = !SpCheats.totem;
                case 4 -> SpCheats.box = (SpCheats.box + 1) % 3;
                default -> theme = (theme + 1) % THEMES.length;
            }
            clicked = i;
            clickTime = System.currentTimeMillis();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            return true;
        }
        return false;
    }
}
