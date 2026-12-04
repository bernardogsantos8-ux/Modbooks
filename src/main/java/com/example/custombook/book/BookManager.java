package com.example.custombook.book;

import com.example.custombook.CustomBookMod;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.*;

/** Lê data/&lt;ns&gt;/custombooks/*.json (livros fixos vindos de Data Packs). */
public class BookManager extends SimpleJsonResourceReloadListener {
    public static final BookManager INSTANCE = new BookManager();

    private volatile Map<String, BookData> books = Map.of();

    private BookManager() {
        super(new Gson(), "custombooks");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, BookData> loaded = new LinkedHashMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            try {
                JsonObject root = entry.getValue().getAsJsonObject();

                String path = entry.getKey().getPath();
                String fileName = path.substring(path.lastIndexOf('/') + 1);

                String id = GsonHelper.getAsString(root, "id", fileName);
                String title = GsonHelper.getAsString(root, "titulo_geral", id);
                int cover = parseColor(GsonHelper.getAsString(root, "cor_capa", ""), BookData.DEFAULT_COVER);
                int page = parseColor(GsonHelper.getAsString(root, "cor_pergaminho", ""), BookData.DEFAULT_PAGE);
                int text = parseColor(GsonHelper.getAsString(root, "cor_texto", ""), BookData.DEFAULT_TEXT);

                List<BookPage> pages = new ArrayList<>();
                JsonArray arr = GsonHelper.getAsJsonArray(root, "paginas", new JsonArray());
                for (JsonElement el : arr) {
                    JsonObject p = el.getAsJsonObject();
                    pages.add(new BookPage(
                            GsonHelper.getAsString(p, "capitulo_romano", ""),
                            GsonHelper.getAsString(p, "subtitulo", ""),
                            GsonHelper.getAsString(p, "texto", ""),
                            GsonHelper.getAsString(p, "imagem", "")));
                }
                loaded.put(id, new BookData(id, title, cover, page, text, List.copyOf(pages)));
            } catch (Exception e) {
                CustomBookMod.LOGGER.error("Falha ao ler o livro {}", entry.getKey(), e);
            }
        }
        this.books = Collections.unmodifiableMap(loaded);
        CustomBookMod.LOGGER.info("{} livro(s) carregado(s).", loaded.size());
    }

    public BookData get(String id) {
        return books.get(id);
    }

    public Collection<String> ids() {
        return books.keySet();
    }

    private static int parseColor(String hex, int fallback) {
        if (hex == null || hex.isBlank()) return fallback;
        try {
            return Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
