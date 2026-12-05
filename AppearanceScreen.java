package com.example.custombook.client.screen;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookTheme;
import com.example.custombook.book.ThemePresets;
import com.example.custombook.book.ThemeSlot;
import com.example.custombook.client.ClientStore;
import com.example.custombook.client.widget.ColorPickerWidget;
import com.example.custombook.util.Colors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Tela "Aparência": escolhe predefinições, seleciona cada elemento do livro (capa, páginas, letras...)
 * e muda a cor dele com o seletor. A prévia no canto mostra o livro com o conteúdo real.
 */
public class AppearanceScreen extends Screen {
    private static final int HEIGHT = 208;
    private static final int OK = 0xE0E0E0, BAD = 0xFF5555;

    private final Screen parent;
    private final BookData sample;
    private final BookTheme initialTheme;
    private final Consumer<BookTheme> onApply;

    private BookTheme theme;
    private ThemeSlot selected = ThemeSlot.COVER;
    private int originalColor;
    private boolean updatingHex = false;
    private String flash = "";
    private int flashTicks = 0;

    private ColorPickerWidget picker;
    private EditBox hexBox;
    private BookRenderer preview;
    private final List<Button> slotButtons = new ArrayList<>();
    private int x0, oy, bx, rx;

    public AppearanceScreen(Screen parent, BookData sample, Consumer<BookTheme> onApply) {
        super(Component.literal("Apar\u00eancia do livro"));
        this.parent = parent;
        this.sample = sample;
        this.initialTheme = sample.theme();
        this.theme = sample.theme();
        this.onApply = onApply;
    }

    @Override
    protected void init() {
        slotButtons.clear();
        x0 = Math.max(4, (this.width - 384) / 2);
        oy = Math.max(2, (this.height - HEIGHT) / 2);
        bx = x0 + 176;   // coluna do seletor
        rx = bx + 116;   // coluna à direita do seletor

        // Predefinições (2 linhas × 3)
        List<ThemePresets.Preset> presets = ThemePresets.ALL;
        for (int i = 0; i < presets.size(); i++) {
            ThemePresets.Preset p = presets.get(i);
            addRenderableWidget(Button.builder(Component.literal(p.name()), b -> applyPreset(p))
                    .bounds(x0 + (i % 3) * 57, oy + 32 + (i / 3) * 16, 54, 14)
                    .tooltip(Tooltip.create(Component.literal(p.description()))).build());
        }

        // Elementos do livro (5 linhas × 2)
        ThemeSlot[] slots = ThemeSlot.values();
        for (int i = 0; i < slots.length; i++) {
            ThemeSlot s = slots[i];
            Button b = Button.builder(Component.literal(s.shortLabel), btn -> select(s))
                    .bounds(x0 + (i % 2) * 86, oy + 78 + (i / 2) * 18, 82, 16)
                    .tooltip(Tooltip.create(Component.literal(s.help))).build();
            slotButtons.add(addRenderableWidget(b));
        }

        // Seletor + HEX + favoritar
        picker = new ColorPickerWidget(bx, oy + 32, theme.get(selected), this::onPickerChange);
        addRenderableWidget(picker);

        hexBox = new EditBox(this.font, rx, oy + 66, 60, 16, Component.literal("HEX"));
        hexBox.setMaxLength(7);
        hexBox.setValue(Colors.toHex(theme.get(selected)));
        hexBox.setResponder(this::onHexChanged);
        addRenderableWidget(hexBox);

        addRenderableWidget(Button.builder(Component.literal("\u2605 Favoritar"), b -> favorite())
                .bounds(rx, oy + 86, 88, 18)
                .tooltip(Tooltip.create(Component.literal("Guarda a cor atual nas favoritas, para usar em qualquer livro."))).build());

        // Rodapé
        int by = oy + 186;
        addRenderableWidget(Button.builder(Component.literal("Desfazer tudo"), b -> undoAll())
                .bounds(x0, by, 110, 20)
                .tooltip(Tooltip.create(Component.literal("Volta para as cores de quando esta tela foi aberta."))).build());
        addRenderableWidget(Button.builder(Component.literal("Aplicar"), b -> apply())
                .bounds(x0 + 384 - 250, by, 120, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> onClose())
                .bounds(x0 + 384 - 124, by, 120, 20).build());

        originalColor = theme.get(selected);
        refreshPreview();
    }

    // ------------------------------------------------------------------ ações

    private void select(ThemeSlot slot) {
        selected = slot;
        originalColor = theme.get(slot);
        syncControls();
    }

    private void applyPreset(ThemePresets.Preset p) {
        theme = p.theme();
        originalColor = theme.get(selected);
        syncControls();
        refreshPreview();
    }

    private void undoAll() {
        theme = initialTheme;
        originalColor = theme.get(selected);
        syncControls();
        refreshPreview();
    }

    /** Atualiza seletor e campo HEX para mostrar a cor do elemento selecionado. */
    private void syncControls() {
        int c = theme.get(selected);
        picker.setColor(c);
        setHex(c);
    }

    private void setHex(int c) {
        updatingHex = true;
        hexBox.setValue(Colors.toHex(c));
        updatingHex = false;
        hexBox.setTextColor(OK);
    }

    private void onPickerChange(int c) {
        setHex(c);
        theme = theme.with(selected, c);
        refreshPreview();
    }

    private void onHexChanged(String s) {
        if (updatingHex) return;
        boolean ok = Colors.isHex(s);
        hexBox.setTextColor(ok ? OK : BAD);
        if (ok) {
            int c = Colors.parseHex(s, 0);
            picker.setColor(c);
            theme = theme.with(selected, c);
            refreshPreview();
        }
    }

    private void favorite() {
        boolean added = ClientStore.addFavorite(picker.getColor());
        flash = added ? "Cor salva nas favoritas!" : "Essa cor j\u00e1 est\u00e1 nas favoritas.";
        flashTicks = 70;
    }

    private void refreshPreview() {
        preview = new BookRenderer(this.font, sample.withTheme(theme));
        preview.setShowImages(false);
        preview.setBounds(BookRenderer.COVER_M, 30, BookRenderer.PAGE_H_MAX);
    }

    private void apply() {
        onApply.accept(theme);
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public void tick() {
        if (flashTicks > 0) flashTicks--;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, oy + 6, 0xFFFFD700);

        g.drawString(this.font, "Predefini\u00e7\u00f5es", x0, oy + 22, 0xA0A0A0);
        g.drawString(this.font, "Elementos do livro", x0, oy + 68, 0xA0A0A0);
        g.drawString(this.font, "Editando: " + selected.shortLabel, bx, oy + 22, 0xFFFFFF);
        g.drawString(this.font, "Favoritas", bx, oy + 32 + ColorPickerWidget.FAV_Y - 10, 0x909090);

        super.render(g, mouseX, mouseY, partialTick);

        // Cor de cada elemento ao lado do nome + destaque do selecionado
        ThemeSlot[] slots = ThemeSlot.values();
        for (int i = 0; i < slots.length; i++) {
            Button b = slotButtons.get(i);
            int sx = b.getX() + b.getWidth() - 14;
            g.fill(sx - 1, b.getY() + 2, sx + 11, b.getY() + 14, 0xFF000000);
            g.fill(sx, b.getY() + 3, sx + 10, b.getY() + 13, Colors.argb(theme.get(slots[i])));
        }
        Button sel = slotButtons.get(selected.ordinal());
        outline(g, sel.getX() - 1, sel.getY() - 1, sel.getWidth() + 2, sel.getHeight() + 2, 0xFFFFFFFF);

        // Antes / depois
        g.fill(rx - 1, oy + 31, rx + 89, oy + 53, 0xFFFFFFFF);
        g.fill(rx, oy + 32, rx + 44, oy + 52, Colors.argb(originalColor));
        g.fill(rx + 44, oy + 32, rx + 88, oy + 52, Colors.argb(theme.get(selected)));
        g.drawString(this.font, "antes", rx, oy + 55, 0x909090);
        g.drawString(this.font, "agora", rx + 50, oy + 55, 0x909090);
        g.drawString(this.font, "HEX", rx + 64, oy + 70, 0x909090);

        // Mensagem
        if (flashTicks > 0) {
            g.drawString(this.font, flash, bx, oy + 158, 0x7FFF7F);
        } else {
            g.drawString(this.font, "Bot\u00e3o direito remove uma favorita.", bx, oy + 158, 0x707070);
        }

        // Prévia ao vivo do livro com o conteúdo real
        float scale = 88f / (BookRenderer.PAGE_W * 2 + BookRenderer.COVER_M * 2);
        g.pose().pushPose();
        g.pose().translate(rx, oy + 112, 0);
        g.pose().scale(scale, scale, 1f);
        preview.render(g, 0, -1000, -1000);
        g.pose().popPose();
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }
}
