package pl.wihura;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

final class MenuScreen extends Screen {
    MenuScreen() {
        super(Text.literal("WihuraMod"));
    }

    @Override
    protected void init() {
        Feature[] all = Feature.values();
        int columns = 3;
        int rows = (all.length + columns - 1) / columns;
        int bw = Math.min(150, (width - 20) / columns - 4);
        int step = Math.max(12, Math.min(22, (height - 30) / rows));
        int x0 = (width - columns * (bw + 4)) / 2;
        for (int i = 0; i < all.length; i++) {
            Feature f = all[i];
            addDrawableChild(ButtonWidget.builder(label(f), button -> {
                f.on = !f.on;
                Options.apply(f);
                Config.save();
                button.setMessage(label(f));
            }).dimensions(x0 + (i % columns) * (bw + 4), 24 + (i / columns) * step, bw, step - 2).build());
        }
    }

    private static Text label(Feature f) {
        return Text.literal((f.on ? "§a● " : "§7○ ") + f.label);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "§b§lWIHURA §f- kliknij, żeby włączyć | ESC - zamknij", width / 2, 9, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}