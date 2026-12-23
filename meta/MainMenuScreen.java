package meta;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class MainMenuScreen extends Screen {
    static boolean classic;
    private static final String[] ITEMS = {"Singleplayer", "Multiplayer", "Mods", "Settings", "Classic menu", "Quit game"};
    private final float[] hover = new float[ITEMS.length];
    private final long opened = System.currentTimeMillis();
    private long last = System.nanoTime();

    public MainMenuScreen() { super(Text.literal("Meta Client")); }
    private int top(int i) { return height / 2 - 62 + i * 24; }
    private boolean over(int i, double x, double y) {
        return x >= width / 2 - 80 && x < width / 2 + 80 && y >= top(i) && y < top(i) + 20;
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.nanoTime();
        float step = Math.min(1, (now - last) / 8e7f); last = now;
        long ms = System.currentTimeMillis();
        // each picture holds for 6 s, then the next fades in over 2 s
        long since = ms - opened;
        int index = (int) (since / 8000 % 2);
        float mix = Math.max(0, since % 8000 - 6000) / 2000f;
        background(c, index, 1);
        if (mix > 0) background(c, (index + 1) % 2, mix);
        c.fill(0, 0, width, height, 0x50000000); // keeps the text readable
        float t = Math.min(1, (ms - opened) / 350f), ease = 1 - (1 - t) * (1 - t);
        int slide = (int) ((1 - ease) * 24);
        var m = c.getMatrices();
        m.pushMatrix(); m.translate(width / 2f, height / 2f - 96 + slide); m.scale(2.5f, 2.5f);
        c.drawCenteredTextWithShadow(textRenderer, "Meta Client", 0, 0, -1);
        m.popMatrix();
        for (int i = 0; i < ITEMS.length; i++) {
            hover[i] += ((over(i, mx, my) ? 1 : 0) - hover[i]) * step;
            int g = Math.round(hover[i] * 4), y = top(i) + slide;
            UI.round(c, width / 2 - 80 - g, y, 160 + g * 2, 20, over(i, mx, my) ? MetaClient.accent() : 0xB0262640);
            c.drawCenteredTextWithShadow(textRenderer, ITEMS[i], width / 2, y + 6, -1);
        }
        c.drawTextWithShadow(textRenderer, "Signed in as " + client.getSession().getUsername(), 6, height - 14, 0xFFAAAACC);
        String v = "Version 1.1.0, Minecraft 1.21.11";
        c.drawTextWithShadow(textRenderer, v, width - textRenderer.getWidth(v) - 6, height - 14, 0xFFAAAACC);
        c.drawTextWithShadow(textRenderer, "New in 1.1.0: main menu, rounded panels", 6, 6, 0xFF8888AA);
    }

    /** Fills the screen without stretching, trimming whichever edges do not fit. */
    private void background(DrawContext c, int i, float alpha) {
        int w = 1280, h = 720;
        if (width * 720 > height * 1280) h = 1280 * height / width; else w = 720 * width / height;
        c.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("metaclient", "textures/gui/bg" + i + ".png"),
            0, 0, (1280 - w) / 2f, i == 1 ? 0 : (720 - h) / 2f, width, height, w, h, 1280, 720, (int) (alpha * 255) << 24 | 0xFFFFFF);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        for (int i = 0; i < ITEMS.length; i++) if (over(i, click.x(), click.y())) {
            switch (i) {
                case 0 -> client.setScreen(new SelectWorldScreen(this));
                case 1 -> client.setScreen(new MultiplayerScreen(this));
                case 2 -> client.setScreen(new MenuScreen(this));
                case 3 -> client.setScreen(new OptionsScreen(this, client.options));
                case 4 -> { classic = true; client.setScreen(new TitleScreen()); }
                default -> client.scheduleStop();
            }
            return true;
        }
        return false;
    }
    @Override public boolean shouldCloseOnEsc() { return false; }
}
