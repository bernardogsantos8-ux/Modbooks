package com.example.custombook.client;

import com.example.custombook.CustomBookMod;
import com.example.custombook.book.BookStorage;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Carrega imagens .png da pasta .minecraft/custombook_images/ e as transforma em texturas. */
public final class ImageManager {
    public record Img(ResourceLocation location, int width, int height) {}

    private static final Map<String, Img> CACHE = new HashMap<>();
    private static final Set<String> FAILED = new HashSet<>();

    private ImageManager() {}

    public static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("custombook_images");
    }

    public static void ensureFolder() {
        try {
            Files.createDirectories(folder());
        } catch (Exception e) {
            CustomBookMod.LOGGER.warn("Não consegui criar a pasta de imagens", e);
        }
    }

    /** Devolve a imagem ou null se o nome for inválido / o arquivo não existir. */
    public static Img get(String name) {
        if (name == null || !BookStorage.IMAGE_NAME.matcher(name).matches()) return null;
        Img cached = CACHE.get(name);
        if (cached != null) return cached;
        if (FAILED.contains(name)) return null;

        Path file = folder().resolve(name);
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            DynamicTexture texture = new DynamicTexture(image);
            ResourceLocation loc = Minecraft.getInstance().getTextureManager().register("custombook_img", texture);
            Img img = new Img(loc, image.getWidth(), image.getHeight());
            CACHE.put(name, img);
            return img;
        } catch (Exception e) {
            FAILED.add(name);
            return null;
        }
    }

    /** Libera as texturas; assim, se você trocar o arquivo, a nova versão aparece ao reabrir o livro. */
    public static void clearCache() {
        for (Img img : CACHE.values()) {
            Minecraft.getInstance().getTextureManager().release(img.location());
        }
        CACHE.clear();
        FAILED.clear();
    }
}
