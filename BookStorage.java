package com.example.custombook.book;

import com.example.custombook.CustomBookMod;
import com.example.custombook.item.CustomBookItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Lê/grava o conteúdo do livro no NBT do item (livros criados e editados dentro do jogo). */
public final class BookStorage {
    public static final String TAG_EDITABLE = "Editable";
    public static final String TAG_CUSTOM = "Custom";
    public static final String TAG_THEME = "Theme";

    public static final int MAX_PAGES = 100;
    public static final int MAX_TEXT = 2500;
    public static final int MAX_TITLE = 60;
    public static final int MAX_SUBTITLE = 80;
    public static final int MAX_ROMAN = 8;
    public static final int MAX_IMAGE = 60;

    /** Só nomes simples de .png (sem pastas), para impedir caminhos maliciosos. */
    public static final Pattern IMAGE_NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,50}\\.png");

    private BookStorage() {}

    public static boolean isEditable(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_EDITABLE);
    }

    public static BookData blank() {
        return new BookData("", "Livro em Branco", BookTheme.DEFAULT, List.of(new BookPage("", "", "", "")));
    }

    /** Devolve o livro do item, ou null se o item aponta para um livro do Data Pack que não existe. */
    public static BookData read(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            if (tag.contains(CustomBookItem.NBT_BOOK_ID)) {
                BookData fromPack = BookManager.INSTANCE.get(tag.getString(CustomBookItem.NBT_BOOK_ID));
                if (fromPack != null) return fromPack;
                if (!tag.contains(TAG_CUSTOM, Tag.TAG_COMPOUND)) return null;
            }
            if (tag.contains(TAG_CUSTOM, Tag.TAG_COMPOUND)) {
                return fromNbt(tag.getCompound(TAG_CUSTOM));
            }
        }
        return blank();
    }

    public static void write(ItemStack stack, BookData book) {
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag c = new CompoundTag();
        c.putString("Title", book.title());
        c.put(TAG_THEME, book.theme().toNbt());
        ListTag list = new ListTag();
        for (BookPage p : book.pages()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("Roman", p.roman());
            pt.putString("Subtitle", p.subtitle());
            pt.putString("Text", p.text());
            pt.putString("Image", p.image());
            list.add(pt);
        }
        c.put("Pages", list);
        tag.put(TAG_CUSTOM, c);
        applyIconTags(tag, book.theme());
        tag.remove(CustomBookItem.NBT_BOOK_ID);
        if (!book.title().isBlank()) {
            stack.setHoverName(Component.literal(book.title())
                    .withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GOLD)));
        }
    }

    /** Cores usadas só pelo ícone do inventário (lidas no cliente sem precisar abrir o livro). */
    public static void applyIconTags(CompoundTag tag, BookTheme theme) {
        tag.putInt(CustomBookItem.NBT_COVER, theme.get(ThemeSlot.COVER));
        tag.putInt(CustomBookItem.NBT_TRIM, theme.get(ThemeSlot.TRIM));
        tag.putInt(CustomBookItem.NBT_PAGE, theme.get(ThemeSlot.PAGE));
    }

    public static ItemStack createBlank() {
        ItemStack stack = new ItemStack(CustomBookMod.CUSTOM_BOOK.get());
        write(stack, blank());
        stack.getOrCreateTag().putBoolean(TAG_EDITABLE, true);
        return stack;
    }

    private static BookData fromNbt(CompoundTag c) {
        ListTag list = c.getList("Pages", Tag.TAG_COMPOUND);
        List<BookPage> pages = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag p = list.getCompound(i);
            pages.add(new BookPage(p.getString("Roman"), p.getString("Subtitle"),
                    p.getString("Text"), p.getString("Image")));
        }

        BookTheme theme;
        if (c.contains(TAG_THEME, Tag.TAG_COMPOUND)) {
            theme = BookTheme.fromNbt(c.getCompound(TAG_THEME));
        } else {
            // Livro salvo na versão anterior: só tinha capa, página e letra
            theme = BookTheme.legacy(
                    c.contains("Cover") ? c.getInt("Cover") : ThemeSlot.COVER.defaultColor,
                    c.contains("Page") ? c.getInt("Page") : ThemeSlot.PAGE.defaultColor,
                    c.contains("Ink") ? c.getInt("Ink") : ThemeSlot.TEXT.defaultColor);
        }
        return sanitize(new BookData("", c.getString("Title"), theme, pages));
    }

    /** Limita tamanhos e valida nomes de imagem. Usado no cliente (antes de enviar) e no servidor (ao receber). */
    public static BookData sanitize(BookData b) {
        List<BookPage> pages = new ArrayList<>();
        for (BookPage p : b.pages()) {
            if (pages.size() >= MAX_PAGES) break;
            String img = clip(p.image(), MAX_IMAGE).trim();
            if (!img.isEmpty() && !IMAGE_NAME.matcher(img).matches()) img = "";
            pages.add(new BookPage(clip(p.roman(), MAX_ROMAN), clip(p.subtitle(), MAX_SUBTITLE),
                    clip(p.text(), MAX_TEXT), img));
        }
        if (pages.isEmpty()) pages.add(new BookPage("", "", "", ""));
        String title = clip(b.title(), MAX_TITLE);
        if (title.isBlank()) title = "Livro";
        return new BookData("", title, b.theme(), List.copyOf(pages));
    }

    private static String clip(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }
}
