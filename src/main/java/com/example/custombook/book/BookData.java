package com.example.custombook.book;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public record BookData(String id, String title, int coverColor, int pageColor, int textColor, List<BookPage> pages) {
    public static final int DEFAULT_COVER = 0x8B1A1A;
    public static final int DEFAULT_PAGE = 0xF1E3C0;
    public static final int DEFAULT_TEXT = 0x3B2A14;

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(title);
        buf.writeInt(coverColor);
        buf.writeInt(pageColor);
        buf.writeInt(textColor);
        buf.writeVarInt(pages.size());
        for (BookPage p : pages) {
            buf.writeUtf(p.roman());
            buf.writeUtf(p.subtitle());
            buf.writeUtf(p.text());
            buf.writeUtf(p.image());
        }
    }

    public static BookData read(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String title = buf.readUtf();
        int cover = buf.readInt();
        int page = buf.readInt();
        int text = buf.readInt();
        int n = buf.readVarInt();
        if (n < 0 || n > 200) throw new IllegalArgumentException("Páginas demais: " + n);
        List<BookPage> pages = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            pages.add(new BookPage(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf()));
        }
        return new BookData(id, title, cover, page, text, pages);
    }
}
