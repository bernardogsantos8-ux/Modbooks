package com.example.custombook.client.screen;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookPage;
import com.example.custombook.client.ImageManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Livro de página dupla desenhado 100% por código (sem PNG de fundo).
 * Dimensões em pixels de GUI: cada página 146 x (até 180); livro aberto = 292 x 180.
 */
public class CustomBookScreen extends Screen {
    // Layout
    private static final int PAGE_W = 146;
    private static final int PAGE_H_MAX = 180;
    private static final int PADDING = 12;
    private static final int ARROW_W = 10, ARROW_H = 14, ARROW_MARGIN = 8;

    // Cores fixas (ARGB)
    private static final int GOLD_DARK = 0xFF8A6A12;
    private static final int GOLD = 0xFFC9A227;
    private static final int GOLD_LIGHT = 0xFFF2D36B;
    private static final int TITLE = 0xFFFFD700;
    private static final int SPINE_RGB = 0x3B2506;

    private final BookData book;
    private final Screen parent;      // se não for null, volta para ele ao fechar (usado no preview do editor)
    private final int pageColor;      // cor do pergaminho
    private final int inkColor;       // cor do texto

    private int spread = 0; // 0 = páginas 1-2, 1 = páginas 3-4...
    private int left, top, pageH;

    public CustomBookScreen(BookData book) {
        this(book, null);
    }

    public CustomBookScreen(BookData book, Screen parent) {
        super(Component.literal(book.title()));
        this.book = book;
        this.parent = parent;
        this.pageColor = 0xFF000000 | book.pageColor();
        this.inkColor = 0xFF000000 | book.textColor();
    }

    private int totalPages() { return book.pages().size(); }
    private int totalSpreads() { return Math.max(1, (totalPages() + 1) / 2); }

    @Override
    protected void init() {
        pageH = Math.min(PAGE_H_MAX, this.height - 76);
        left = (this.width - PAGE_W * 2) / 2;
        top = (this.height - pageH) / 2;
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g); // fundo escurecido

        // Título geral, dourado, centralizado, com sombra
        g.pose().pushPose();
        g.pose().translate(this.width / 2f, top - 20, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawCenteredString(this.font, Component.literal(book.title()).withStyle(ChatFormatting.BOLD), 0, 0, TITLE);
        g.pose().popPose();

        // Sombra projetada do livro
        g.fill(left + 4, top + 4, left + PAGE_W * 2 + 4, top + pageH + 4, 0x66000000);

        int leftIdx = spread * 2;
        drawPage(g, left, leftIdx, true);
        drawPage(g, left + PAGE_W, leftIdx + 1, false);

        // Linha da dobra central
        g.fill(left + PAGE_W - 1, top + 2, left + PAGE_W + 1, top + pageH - 2, GOLD_DARK);

        // Setas
        boolean hasPrev = spread > 0;
        boolean hasNext = spread < totalSpreads() - 1;
        drawArrow(g, prevX(), arrowY(), true, hasPrev, hasPrev && inArrow(mouseX, mouseY, prevX()));
        drawArrow(g, nextX(), arrowY(), false, hasNext, hasNext && inArrow(mouseX, mouseY, nextX()));

        // Contador "X–Y de Z"
        int start = leftIdx + 1;
        int end = Math.min(leftIdx + 2, totalPages());
        Component counter = (start >= end)
                ? Component.translatable("custombook.counter.single", start, totalPages())
                : Component.translatable("custombook.counter", start, end, totalPages());
        g.drawCenteredString(this.font, counter, this.width / 2, top + pageH + 8, 0xFFFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawPage(GuiGraphics g, int x, int index, boolean isLeft) {
        // Moldura dourada (3 camadas) + pergaminho, cantos externos chanfrados
        layer(g, x, isLeft, 0, 4, GOLD_DARK);
        layer(g, x, isLeft, 1, 3, GOLD);
        layer(g, x, isLeft, 3, 2, pageColor);

        // Sombra interna na dobra central
        int shadowW = 18;
        for (int i = 0; i < shadowW; i++) {
            float t = 1f - i / (float) shadowW;
            int alpha = (int) (110 * t * t);
            int col = isLeft ? x + PAGE_W - 3 - i : x + 2 + i;
            g.fill(col, top + 3, col + 1, top + pageH - 3, (alpha << 24) | SPINE_RGB);
        }

        if (index >= totalPages()) return; // página em branco (livro com nº ímpar de páginas)

        BookPage page = book.pages().get(index);
        int cx = x + PAGE_W / 2;
        int tx = x + PADDING;
        int maxW = PAGE_W - PADDING * 2;
        int y = top + 10;
        int limit = top + pageH - 18;

        // Emblema com algarismo romano
        if (!page.roman().isBlank()) {
            drawEmblem(g, cx, y + 11, page.roman());
            y += 28;
        }

        // Subtítulo em negrito ("&" vira código de formatação do Minecraft)
        if (!page.subtitle().isBlank()) {
            List<FormattedCharSequence> lines = this.font.split(
                    Component.literal(fmt(page.subtitle())).withStyle(ChatFormatting.BOLD), maxW);
            for (FormattedCharSequence line : lines) {
                g.drawString(this.font, line, cx - this.font.width(line) / 2, y, inkColor, false);
                y += 10;
            }
            g.fill(cx - 22, y + 1, cx + 22, y + 2, GOLD);
            y += 8;
        }

        // Imagem (arquivo .png da pasta custombook_images)
        if (!page.image().isBlank()) {
            ImageManager.Img img = ImageManager.get(page.image());
            if (img != null) {
                int maxH = Math.max(24, (limit - y) * 3 / 5);
                float scale = Math.min(maxW / (float) img.width(), maxH / (float) img.height());
                int dw = Math.max(1, Math.round(img.width() * scale));
                int dh = Math.max(1, Math.round(img.height() * scale));
                int ix = cx - dw / 2;
                g.fill(ix - 1, y - 1, ix + dw + 1, y + dh + 1, GOLD_DARK);
                g.blit(img.location(), ix, y, dw, dh, 0f, 0f, img.width(), img.height(), img.width(), img.height());
                y += dh + 6;
            } else {
                g.drawString(this.font, "[imagem n\u00e3o encontrada]", tx, y, 0xFF9A3B2E, false);
                y += 11;
            }
        }

        // Texto corrido (alinhado à esquerda, com quebra automática; "\n" = novo parágrafo)
        outer:
        for (String paragraph : page.text().split("\n", -1)) {
            if (paragraph.isEmpty()) { y += 5; continue; }
            for (FormattedCharSequence line : this.font.split(Component.literal(fmt(paragraph)), maxW)) {
                if (y + 9 > limit) break outer;
                g.drawString(this.font, line, tx, y, inkColor, false);
                y += 9;
            }
        }

        // Número da página (centro inferior)
        String number = String.valueOf(index + 1);
        g.drawString(this.font, number, cx - this.font.width(number) / 2, top + pageH - 14, inkColor, false);
    }

    /** Troca "&" por "§" para permitir cores e estilos (&6 dourado, &l negrito, &o itálico...). */
    private static String fmt(String s) {
        return s.replace('&', '\u00A7');
    }

    /** Desenha uma camada retangular com cantos externos chanfrados; o lado da dobra fica reto. */
    private void layer(GuiGraphics g, int x, boolean isLeft, int inset, int cut, int color) {
        int x1 = x + (isLeft ? inset : 0);
        int x2 = x + PAGE_W - (isLeft ? 0 : inset);
        int y1 = top + inset;
        int y2 = top + pageH - inset;
        for (int i = 0; i < cut; i++) {
            int d = cut - i;
            int a = isLeft ? x1 + d : x1;
            int b = isLeft ? x2 : x2 - d;
            g.fill(a, y1 + i, b, y1 + i + 1, color);
            g.fill(a, y2 - i - 1, b, y2 - i, color);
        }
        g.fill(x1, y1 + cut, x2, y2 - cut, color);
    }

    private void drawEmblem(GuiGraphics g, int cx, int cy, String roman) {
        disc(g, cx, cy, 11, GOLD_DARK);
        disc(g, cx, cy, 10, GOLD);
        disc(g, cx, cy, 8, 0xFFF8E7A8);

        int w = this.font.width(roman);
        float s = Math.min(1f, 14f / w);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(s, s, 1f);
        g.drawString(this.font, roman, -w / 2, -4, 0xFF6B4E1A, false);
        g.pose().popPose();
    }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private void drawArrow(GuiGraphics g, int x, int y, boolean pointLeft, boolean enabled, boolean hover) {
        int color = !enabled ? 0xFFA8996A : hover ? GOLD_LIGHT : GOLD;
        int cy = y + ARROW_H / 2;
        for (int pass = 0; pass < 2; pass++) {
            int off = pass == 0 ? 1 : 0;
            int col = pass == 0 ? 0xAA3B2506 : color;
            for (int c = 0; c < ARROW_W; c++) {
                int half = (int) (c * (ARROW_H / 2f) / ARROW_W);
                int px = (pointLeft ? x + c : x + ARROW_W - 1 - c) + off;
                g.fill(px, cy - half + off, px + 1, cy + half + 1 + off, col);
            }
        }
    }

    // ------------------------------------------------------------- navegação

    private int prevX() { return left + ARROW_MARGIN; }
    private int nextX() { return left + PAGE_W * 2 - ARROW_MARGIN - ARROW_W; }
    private int arrowY() { return top + pageH - ARROW_MARGIN - ARROW_H; }

    private boolean inArrow(double mx, double my, int ax) {
        return mx >= ax - 2 && mx <= ax + ARROW_W + 2 && my >= arrowY() - 2 && my <= arrowY() + ARROW_H + 2;
    }

    private void turn(int dir) {
        int next = spread + dir;
        if (next < 0 || next >= totalSpreads()) return;
        spread = next;
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (inArrow(mx, my, prevX())) { turn(-1); return true; }
            if (inArrow(mx, my, nextX())) { turn(1); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        turn(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            turn(-1); return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(1); return true;
        }
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (parent != null && this.minecraft != null) {
            this.minecraft.setScreen(parent);
        } else {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        ImageManager.clearCache();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
