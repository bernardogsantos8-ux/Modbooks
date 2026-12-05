package com.example.custombook.book;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public record BookData(String id, String title, BookTheme theme, List<BookPage> pages) {

    public BookData withTheme(BookTheme newTheme) {
        return new BookData(id, title, newTheme, pages);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(title);
        theme.write(buf);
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
        BookTheme theme = BookTheme.read(buf);
        int n = buf.readVarInt();
        if (n < 0 || n > 200) throw new IllegalArgumentException("Páginas demais: " + n);
        List<BookPage> pages = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            pages.add(new BookPage(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf()));
        }
        return new BookData(id, title, theme, pages);
    }
}
