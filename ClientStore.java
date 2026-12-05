package com.example.custombook.client;

import com.example.custombook.CustomBookMod;
import com.example.custombook.util.Colors;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Preferências do jogador guardadas no computador dele (.minecraft/config). Por enquanto: cores favoritas. */
public final class ClientStore {
    public static final int MAX_FAVORITES = 12;

    private static List<Integer> favorites;

    private ClientStore() {}

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("custombook_favorites.json");
    }

    public static List<Integer> favorites() {
        if (favorites == null) load();
        return Collections.unmodifiableList(favorites);
    }

    /** @return false se a cor já era favorita. */
    public static boolean addFavorite(int rgb) {
        if (favorites == null) load();
        rgb &= 0xFFFFFF;
        if (favorites.contains(rgb)) return false;
        favorites.add(0, rgb);
        while (favorites.size() > MAX_FAVORITES) favorites.remove(favorites.size() - 1);
        save();
        return true;
    }

    public static void removeFavorite(int rgb) {
        if (favorites == null) load();
        if (favorites.remove(Integer.valueOf(rgb & 0xFFFFFF))) save();
    }

    private static void load() {
        favorites = new ArrayList<>();
        Path f = file();
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            String[] list = new Gson().fromJson(r, String[].class);
            if (list == null) return;
            for (String s : list) {
                if (Colors.isHex(s) && favorites.size() < MAX_FAVORITES) favorites.add(Colors.parseHex(s, 0));
            }
        } catch (Exception e) {
            CustomBookMod.LOGGER.warn("Não consegui ler as cores favoritas", e);
        }
    }

    private static void save() {
        Path f = file();
        try {
            Files.createDirectories(f.getParent());
            List<String> out = new ArrayList<>();
            for (int c : favorites) out.add(Colors.toHex(c));
            try (Writer w = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
                new Gson().toJson(out, w);
            }
        } catch (Exception e) {
            CustomBookMod.LOGGER.warn("Não consegui salvar as cores favoritas", e);
        }
    }
}
