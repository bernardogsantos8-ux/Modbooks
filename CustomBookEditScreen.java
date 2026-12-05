package com.example.custombook.client.screen;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookPage;
import com.example.custombook.book.BookStorage;
import com.example.custombook.book.BookTheme;
import com.example.custombook.book.ThemeSlot;
import com.example.custombook.client.ImageManager;
import com.example.custombook.network.BookNetworking;
import com.example.custombook.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;

/** Editor do livro dentro do jogo: título, aparência (tema de cores), páginas, texto e imagens. */
public class CustomBookEditScreen extends Screen {
    private static final int OK_COLOR = 0xE0E0E0;
    private static final int BAD_COLOR = 0xFF5555;
    private static final int APPEARANCE_W = 116;

    private static final class EditPage {
        String roman, subtitle, text, image;

        EditPage(BookPage p) {
            this.roman = p.roman();
            this.subtitle = p.subtitle();
            this.text = p.text();
            this.image = p.image();
        }
    }

    private final InteractionHand hand;
    private final List<EditPage> pages = new ArrayList<>();
    private String bookTitle;
    private BookTheme theme;
    private int current = 0;

    private EditBox titleBox, romanBox, subtitleBox, imageBox;
    private MultiLineEditBox textBox;
    private Button prevBtn, nextBtn, addBtn, delBtn;
    private int x0, panelW, appearanceX;

    public CustomBookEditScreen(InteractionHand hand, BookData book) {
        super(Component.literal("Editor de livro"));
        this.hand = hand;
        this.bookTitle = book.title();
        this.theme = book.theme();
        for (BookPage p : book.pages()) pages.add(new EditPage(p));
        if (pages.isEmpty()) pages.add(new EditPage(new BookPage("", "", "", "")));
        ImageManager.ensureFolder();
    }

    // ------------------------------------------------------------------ init

    @Override
    protected void init() {
        panelW = Math.min(this.width - 20, 400);
        x0 = (this.width - panelW) / 2;

        int titleW = panelW - APPEARANCE_W - 6;
        appearanceX = x0 + titleW + 6;

        titleBox = box(x0, 23, titleW, BookStorage.MAX_TITLE, bookTitle, "T\u00edtulo");
        addRenderableWidget(Button.builder(Component.literal("Apar\u00eancia..."), b -> openAppearance())
                .bounds(appearanceX, 22, APPEARANCE_W, 20)
                .tooltip(Tooltip.create(Component.literal(
                        "Cores da capa, das p\u00e1ginas, das letras, das bordas e mais. Tem predefini\u00e7\u00f5es e seletor de cor.")))
                .build());

        prevBtn = addRenderableWidget(Button.builder(Component.literal("<"), b -> changePage(-1))
                .bounds(x0, 46, 24, 20).build());
        nextBtn = addRenderableWidget(Button.builder(Component.literal(">"), b -> changePage(1))
                .bounds(x0 + 28, 46, 24, 20).build());
        addBtn = addRenderableWidget(Button.builder(Component.literal("+ Nova p\u00e1gina"), b -> addPage())
                .bounds(x0 + panelW - 156, 46, 96, 20).build());
        delBtn = addRenderableWidget(Button.builder(Component.literal("Excluir"), b -> deletePage())
                .bounds(x0 + panelW - 56, 46, 56, 20).build());

        int romanW = 60, imgW = 120;
        int subW = panelW - romanW - imgW - 12;
        romanBox = box(x0, 81, romanW, BookStorage.MAX_ROMAN, "", "Cap\u00edtulo");
        subtitleBox = box(x0 + romanW + 6, 81, subW, BookStorage.MAX_SUBTITLE, "", "Subt\u00edtulo");
        imageBox = box(x0 + romanW + subW + 12, 81, imgW, BookStorage.MAX_IMAGE, "", "Imagem");
        imageBox.setResponder(s -> imageBox.setTextColor(
                s.isBlank() || BookStorage.IMAGE_NAME.matcher(s.trim()).matches() ? OK_COLOR : BAD_COLOR));

        int textY = 113;
        int textH = Math.max(40, this.height - 48 - textY);
        textBox = new MultiLineEditBox(this.font, x0, textY, panelW, textH,
                Component.literal("Escreva o texto desta p\u00e1gina..."), Component.literal("Texto"));
        addRenderableWidget(textBox);

        int by = this.height - 24;
        int bw = (panelW - 12) / 3;
        addRenderableWidget(Button.builder(Component.literal("Pr\u00e9-visualizar"), b -> preview())
                .bounds(x0, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Salvar e fechar"), b -> save())
                .bounds(x0 + bw + 6, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> onClose())
                .bounds(x0 + 2 * (bw + 6), by, bw, 20).build());

        loadPage();
    }

    private EditBox box(int x, int y, int w, int max, String value, String label) {
        EditBox b = new EditBox(this.font, x, y, w, 18, Component.literal(label));
        b.setMaxLength(max);
        b.setValue(value);
        addRenderableWidget(b);
        return b;
    }

    // ----------------------------------------------------------- páginas

    private void commitPage() {
        EditPage p = pages.get(current);
        p.roman = romanBox.getValue();
        p.subtitle = subtitleBox.getValue();
        p.image = imageBox.getValue();
        p.text = textBox.getValue();
    }

    private void commitAll() {
        commitPage();
        bookTitle = titleBox.getValue();
    }

    private void loadPage() {
        EditPage p = pages.get(current);
        romanBox.setValue(p.roman);
        subtitleBox.setValue(p.subtitle);
        imageBox.setValue(p.image);
        textBox.setValue(p.text);
        updateButtons();
    }

    private void updateButtons() {
        prevBtn.active = current > 0;
        nextBtn.active = current < pages.size() - 1;
        delBtn.active = pages.size() > 1;
        addBtn.active = pages.size() < BookStorage.MAX_PAGES;
    }

    private void changePage(int delta) {
        commitPage();
        current = Math.max(0, Math.min(pages.size() - 1, current + delta));
        loadPage();
    }

    private void addPage() {
        commitPage();
        pages.add(current + 1, new EditPage(new BookPage("", "", "", "")));
        current++;
        loadPage();
    }

    private void deletePage() {
        if (pages.size() <= 1) return;
        commitPage();
        pages.remove(current);
        current = Math.min(current, pages.size() - 1);
        loadPage();
    }

    // --------------------------------------------------------- ações

    private BookData buildBook() {
        List<BookPage> list = new ArrayList<>();
        for (EditPage p : pages) list.add(new BookPage(p.roman, p.subtitle, p.text, p.image.trim()));
        return BookStorage.sanitize(new BookData("", bookTitle, theme, list));
    }

    private void openAppearance() {
        commitAll();
        Minecraft.getInstance().setScreen(new AppearanceScreen(this, buildBook(), t -> this.theme = t));
    }

    private void preview() {
        commitAll();
        Minecraft.getInstance().setScreen(new CustomBookScreen(buildBook(), this));
    }

    private void save() {
        commitAll();
        BookNetworking.sendSave(hand, buildBook());
        onClose();
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        if (textBox != null) commitAll(); // não perde o que foi digitado ao mudar o tamanho da janela
        super.resize(mc, w, h);
    }

    // ---------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 4, 0xFFFFD700);

        g.drawString(this.font, "T\u00edtulo do livro", titleBox.getX(), 14, 0xA0A0A0);

        // Faixa com as cores atuais do tema, para ver a identidade do livro de relance
        ThemeSlot[] slots = ThemeSlot.values();
        for (int i = 0; i < slots.length; i++) {
            int sx = appearanceX + i * 11;
            g.fill(sx, 12, sx + 9, 21, 0xFFFFFFFF);
            g.fill(sx + 1, 13, sx + 8, 20, Colors.argb(theme.get(slots[i])));
        }

        g.drawString(this.font, "P\u00e1gina " + (current + 1) + " de " + pages.size(), x0 + 60, 52, 0xFFFFFF);

        g.drawString(this.font, "Cap\u00edtulo", romanBox.getX(), 72, 0xA0A0A0);
        g.drawString(this.font, "Subt\u00edtulo", subtitleBox.getX(), 72, 0xA0A0A0);
        g.drawString(this.font, "Imagem (.png)", imageBox.getX(), 72, 0xA0A0A0);
        g.drawString(this.font, "Texto da p\u00e1gina", x0, 104, 0xA0A0A0);

        g.drawString(this.font, "Imagens: coloque .png em .minecraft/custombook_images", x0, this.height - 44, 0x808080);
        g.drawString(this.font, "Texto: &6 cor, &l negrito, &o it\u00e1lico. Esc cancela.", x0, this.height - 34, 0x808080);

        super.render(g, mouseX, mouseY, partialTick);
    }
}
