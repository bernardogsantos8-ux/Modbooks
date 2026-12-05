package com.example.custombook.client.screen;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookPage;
import com.example.custombook.book.BookTheme;
import com.example.custombook.book.ThemeSlot;
import com.example.custombook.client.ImageManager;
import com.example.custombook.util.Colors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Desenha o livro aberto usando somente as cores do {@link BookTheme}.
 * É usado pela tela de leitura e pela prévia ao vivo do editor (que o desenha em escala reduzida).
 *
 * Camadas, de fora para dentro: capa de couro → friso da capa → borda da página → papel → conteúdo.
 */
public final class BookRenderer {
    public static final int PAGE_W = 146;
    public static final int PAGE_H_MAX = 180;
    /** Espessura da capa visível ao redor das páginas. */
    public static final int COVER_M = 6;

    private static final int PADDING = 12;
    private static final int ARROW_W = 10, ARROW_H = 14, ARROW_MARGIN = 8;
    private static final int SPINE_RGB = 0x3B2506;

    private final Font font;
    private BookData book;
    private boolean showImages = true;

    // Cores do tema já em ARGB
    private int cover, coverDark, coverLight, trim, page, text, title, subtitle, border, borderDark, accent, nav, number;

    private int left, top, pageH;

    public BookRenderer(Font font, BookData book) {
        this.font = font;
        setBook(book);
    }

    public void setBook(BookData book) {
        this.book = book;
        BookTheme t = book.theme();
        cover = Colors.argb(t.get(ThemeSlot.COVER));
        coverDark = Colors.argb(Colors.darken(t.get(ThemeSlot.COVER), 0.45f));
        coverLight = Colors.argb(Colors.lighten(t.get(ThemeSlot.COVER), 0.18f));
        trim = Colors.argb(t.get(ThemeSlot.TRIM));
        page = Colors.argb(t.get(ThemeSlot.PAGE));
        text = Colors.argb(t.get(ThemeSlot.TEXT));
        title = Colors.argb(t.get(ThemeSlot.TITLE));
        subtitle = Colors.argb(t.get(ThemeSlot.SUBTITLE));
        border = Colors.argb(t.get(ThemeSlot.BORDER));
        borderDark = Colors.argb(Colors.darken(t.get(ThemeSlot.BORDER), 0.4f));
        accent = Colors.argb(t.get(ThemeSlot.ACCENT));
        nav = Colors.argb(t.get(ThemeSlot.NAV));
        number = Colors.argb(t.get(ThemeSlot.NUMBER));
    }

    public void setShowImages(boolean showImages) {
        this.showImages = showImages;
    }

    /** left/top = canto superior esquerdo da área das páginas (sem a capa). */
    public void setBounds(int left, int top, int pageH) {
        this.left = left;
        this.top = top;
        this.pageH = pageH;
    }

    public int totalPages() { return book.pages().size(); }
    public int totalSpreads() { return Math.max(1, (totalPages() + 1) / 2); }

    // ---------------------------------------------------------------- desenho

    public void render(GuiGraphics g, int spread, int mouseX, int mouseY) {
        drawTitle(g);
        drawCover(g);

        int leftIdx = spread * 2;
        drawPage(g, left, leftIdx, true);
        drawPage(g, left + PAGE_W, leftIdx + 1, false);

        // Linha da dobra central
        g.fill(left + PAGE_W - 1, top + 2, left + PAGE_W + 1, top + pageH - 2, borderDark);

        // Setas
        boolean hasPrev = spread > 0;
        boolean hasNext = spread < totalSpreads() - 1;
        drawArrow(g, prevX(), arrowY(), true, hasPrev, hasPrev && overPrev(mouseX, mouseY));
        drawArrow(g, nextX(), arrowY(), false, hasNext, hasNext && overNext(mouseX, mouseY));

        // Contador "X–Y de Z" abaixo do livro
        int start = leftIdx + 1;
        int end = Math.min(leftIdx + 2, totalPages());
        Component counter = (start >= end)
                ? Component.translatable("custombook.counter.single", start, totalPages())
                : Component.translatable("custombook.counter", start, end, totalPages());
        g.drawCenteredString(font, counter, left + PAGE_W, top + pageH + COVER_M + 6, nav);
    }

    private void drawTitle(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(left + PAGE_W, top - COVER_M - 18, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawCenteredString(font, Component.literal(book.title()).withStyle(ChatFormatting.BOLD), 0, 0, title);
        g.pose().popPose();
    }

    /** A capa física: couro + friso, visível como moldura ao redor das páginas. */
    private void drawCover(GuiGraphics g) {
        int x1 = left - COVER_M, y1 = top - COVER_M;
        int x2 = left + PAGE_W * 2 + COVER_M, y2 = top + pageH + COVER_M;

        g.fill(x1 + 4, y1 + 4, x2 + 4, y2 + 4, 0x66000000);                 // sombra projetada
        chamfer(g, x1, y1, x2, y2, 5, coverDark, true, true);               // contorno
        chamfer(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, 4, cover, true, true);   // couro
        g.fill(x1 + 6, y1 + 1, x2 - 6, y1 + 2, coverLight);                 // brilho do topo
        chamfer(g, x1 + 3, y1 + 3, x2 - 3, y2 - 3, 3, trim, true, true);    // friso
        chamfer(g, x1 + 4, y1 + 4, x2 - 4, y2 - 4, 2, cover, true, true);   // couro interno
    }

    private void drawPage(GuiGraphics g, int x, int index, boolean isLeft) {
        // Borda (2 camadas) + papel, cantos externos chanfrados
        layer(g, x, isLeft, 0, 4, borderDark);
        layer(g, x, isLeft, 1, 3, border);
        layer(g, x, isLeft, 3, 2, page);

        // Sombra interna na dobra central
        int shadowW = 18;
        for (int i = 0; i < shadowW; i++) {
            float t = 1f - i / (float) shadowW;
            int alpha = (int) (110 * t * t);
            int col = isLeft ? x + PAGE_W - 3 - i : x + 2 + i;
            g.fill(col, top + 3, col + 1, top + pageH - 3, (alpha << 24) | SPINE_RGB);
        }

        if (index >= totalPages()) return; // página em branco (nº ímpar de páginas)

        BookPage p = book.pages().get(index);
        int cx = x + PAGE_W / 2;
        int tx = x + PADDING;
        int maxW = PAGE_W - PADDING * 2;
        int y = top + 10;
        int limit = top + pageH - 18;

        // Emblema com algarismo romano
        if (!p.roman().isBlank()) {
            drawEmblem(g, cx, y + 11, p.roman());
            y += 28;
        }

        // Subtítulo em negrito ("&" vira código de formatação do Minecraft)
        if (!p.subtitle().isBlank()) {
            List<FormattedCharSequence> lines = font.split(
                    Component.literal(fmt(p.subtitle())).withStyle(ChatFormatting.BOLD), maxW);
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, cx - font.width(line) / 2, y, subtitle, false);
                y += 10;
            }
            g.fill(cx - 22, y + 1, cx + 22, y + 2, accent);
            y += 8;
        }

        // Imagem (arquivo .png da pasta custombook_images)
        if (showImages && !p.image().isBlank()) {
            ImageManager.Img img = ImageManager.get(p.image());
            if (img != null) {
                int maxH = Math.max(24, (limit - y) * 3 / 5);
                float scale = Math.min(maxW / (float) img.width(), maxH / (float) img.height());
                int dw = Math.max(1, Math.round(img.width() * scale));
                int dh = Math.max(1, Math.round(img.height() * scale));
                int ix = cx - dw / 2;
                g.fill(ix - 1, y - 1, ix + dw + 1, y + dh + 1, border);
                g.blit(img.location(), ix, y, dw, dh, 0f, 0f, img.width(), img.height(), img.width(), img.height());
                y += dh + 6;
            } else {
                g.drawString(font, "[imagem n\u00e3o encontrada]", tx, y, 0xFF9A3B2E, false);
                y += 11;
            }
        }

        // Texto corrido (alinhado à esquerda, com quebra automática; "\n" = novo parágrafo)
        outer:
        for (String paragraph : p.text().split("\n", -1)) {
            if (paragraph.isEmpty()) { y += 5; continue; }
            for (FormattedCharSequence line : font.split(Component.literal(fmt(paragraph)), maxW)) {
                if (y + 9 > limit) break outer;
                g.drawString(font, line, tx, y, text, false);
                y += 9;
            }
        }

        // Número da página (centro inferior)
        String n = String.valueOf(index + 1);
        g.drawString(font, n, cx - font.width(n) / 2, top + pageH - 14, number, false);
    }

    /** Troca "&" por "§" para permitir cores e estilos (&6 dourado, &l negrito, &o itálico...). */
    private static String fmt(String s) {
        return s.replace('&', '\u00A7');
    }

    /** Camada retangular com cantos externos chanfrados; o lado da dobra fica reto. */
    private void layer(GuiGraphics g, int x, boolean isLeft, int inset, int cut, int color) {
        int x1 = x + (isLeft ? inset : 0);
        int x2 = x + PAGE_W - (isLeft ? 0 : inset);
        chamfer(g, x1, top + inset, x2, top + pageH - inset, cut, color, isLeft, !isLeft);
    }

    private static void chamfer(GuiGraphics g, int x1, int y1, int x2, int y2, int cut, int color,
                                boolean cutLeft, boolean cutRight) {
        for (int i = 0; i < cut; i++) {
            int d = cut - i;
            int a = cutLeft ? x1 + d : x1;
            int b = cutRight ? x2 - d : x2;
            g.fill(a, y1 + i, b, y1 + i + 1, color);
            g.fill(a, y2 - i - 1, b, y2 - i, color);
        }
        g.fill(x1, y1 + cut, x2, y2 - cut, color);
    }

    private void drawEmblem(GuiGraphics g, int cx, int cy, String roman) {
        int accentRgb = accent & 0xFFFFFF;
        disc(g, cx, cy, 11, Colors.argb(Colors.darken(accentRgb, 0.45f)));
        disc(g, cx, cy, 10, accent);
        disc(g, cx, cy, 8, Colors.argb(Colors.lighten(accentRgb, 0.7f)));

        int w = font.width(roman);
        float s = Math.min(1f, 14f / w);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(s, s, 1f);
        g.drawString(font, roman, -w / 2, -4, Colors.argb(Colors.darken(accentRgb, 0.55f)), false);
        g.pose().popPose();
    }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private void drawArrow(GuiGraphics g, int x, int y, boolean pointLeft, boolean enabled, boolean hover) {
        int navRgb = nav & 0xFFFFFF;
        int color = !enabled ? Colors.argb(Colors.mix(navRgb, page & 0xFFFFFF, 0.6f))
                : hover ? Colors.argb(Colors.lighten(navRgb, 0.35f)) : nav;
        int cy = y + ARROW_H / 2;
        for (int pass = 0; pass < 2; pass++) {
            int off = pass == 0 ? 1 : 0;
            int col = pass == 0 ? 0x88000000 : color;
            for (int c = 0; c < ARROW_W; c++) {
                int half = (int) (c * (ARROW_H / 2f) / ARROW_W);
                int px = (pointLeft ? x + c : x + ARROW_W - 1 - c) + off;
                g.fill(px, cy - half + off, px + 1, cy + half + 1 + off, col);
            }
        }
    }

    // ------------------------------------------------------------- setas (hit-test)

    private int prevX() { return left + ARROW_MARGIN; }
    private int nextX() { return left + PAGE_W * 2 - ARROW_MARGIN - ARROW_W; }
    private int arrowY() { return top + pageH - ARROW_MARGIN - ARROW_H; }

    public boolean overPrev(double mx, double my) { return inArrow(mx, my, prevX()); }
    public boolean overNext(double mx, double my) { return inArrow(mx, my, nextX()); }

    private boolean inArrow(double mx, double my, int ax) {
        return mx >= ax - 2 && mx <= ax + ARROW_W + 2 && my >= arrowY() - 2 && my <= arrowY() + ARROW_H + 2;
    }
}
