package com.example.custombook.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Arrays;

/** Identidade visual completa de um livro: uma cor (RGB) para cada {@link ThemeSlot}. Imutável. */
public final class BookTheme {
    public static final BookTheme DEFAULT = defaults();

    private final int[] colors;

    private BookTheme(int[] colors) {
        this.colors = colors;
    }

    private static BookTheme defaults() {
        ThemeSlot[] slots = ThemeSlot.values();
        int[] c = new int[slots.length];
        for (ThemeSlot s : slots) c[s.ordinal()] = s.defaultColor;
        return new BookTheme(c);
    }

    /** Cores na mesma ordem de {@link ThemeSlot}. */
    public static BookTheme of(int... rgb) {
        ThemeSlot[] slots = ThemeSlot.values();
        int[] c = new int[slots.length];
        for (ThemeSlot s : slots) {
            c[s.ordinal()] = s.ordinal() < rgb.length ? rgb[s.ordinal()] & 0xFFFFFF : s.defaultColor;
        }
        return new BookTheme(c);
    }

    /** Livros criados antes do sistema de temas tinham só capa, página e letra. */
    public static BookTheme legacy(int cover, int page, int ink) {
        return DEFAULT.with(ThemeSlot.COVER, cover)
                .with(ThemeSlot.PAGE, page)
                .with(ThemeSlot.TEXT, ink)
                .with(ThemeSlot.SUBTITLE, ink);
    }

    public int get(ThemeSlot slot) {
        return colors[slot.ordinal()];
    }

    public BookTheme with(ThemeSlot slot, int rgb) {
        int[] c = colors.clone();
        c[slot.ordinal()] = rgb & 0xFFFFFF;
        return new BookTheme(c);
    }

    // ------------------------------------------------------------ persistência

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        for (ThemeSlot s : ThemeSlot.values()) tag.putInt(s.nbtKey, get(s));
        return tag;
    }

    public static BookTheme fromNbt(CompoundTag tag) {
        BookTheme t = DEFAULT;
        for (ThemeSlot s : ThemeSlot.values()) {
            if (tag.contains(s.nbtKey)) t = t.with(s, tag.getInt(s.nbtKey));
        }
        return t;
    }

    public void write(FriendlyByteBuf buf) {
        for (ThemeSlot s : ThemeSlot.values()) buf.writeInt(get(s));
    }

    public static BookTheme read(FriendlyByteBuf buf) {
        BookTheme t = DEFAULT;
        for (ThemeSlot s : ThemeSlot.values()) t = t.with(s, buf.readInt());
        return t;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BookTheme other && Arrays.equals(colors, other.colors);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(colors);
    }
}
