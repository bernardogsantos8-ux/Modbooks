package com.example.custombook.book;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public record BookData(String id, String title, int coverColor, List<BookPage> pages) {

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(title);
        buf.writeInt(coverColor);
        buf.writeVarInt(pages.size());
        for (BookPage p : pages) {
            buf.writeUtf(p.roman());
            buf.writeUtf(p.subtitle());
            buf.writeUtf(p.text());
        }
    }

    public static BookData read(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String title = buf.readUtf();
        int color = buf.readInt();
        int n = buf.readVarInt();
        List<BookPage> pages = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            pages.add(new BookPage(buf.readUtf(), buf.readUtf(), buf.readUtf()));
        }
        return new BookData(id, title, color, pages);
    }
}
