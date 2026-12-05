package com.example.custombook.book;

import com.example.custombook.CustomBookMod;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.example.custombook.util.Colors;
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
                BookTheme theme = parseTheme(root);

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
                loaded.put(id, new BookData(id, title, theme, List.copyOf(pages)));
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

    /**
     * Aceita as chaves de cor direto na raiz do JSON (formato antigo: cor_capa, cor_pergaminho, cor_texto)
     * e/ou dentro de um objeto "tema" com todas as chaves de {@link ThemeSlot#jsonKey}.
     */
    private static BookTheme parseTheme(JsonObject root) {
        BookTheme t = BookTheme.DEFAULT;

        String legacyPage = GsonHelper.getAsString(root, "cor_pergaminho", "");
        if (!legacyPage.isBlank()) {
            t = t.with(ThemeSlot.PAGE, Colors.parseHex(legacyPage, t.get(ThemeSlot.PAGE)));
        }
        t = applyColors(root, t);

        if (root.has("tema") && root.get("tema").isJsonObject()) {
            t = applyColors(root.getAsJsonObject("tema"), t);
        }
        return t;
    }

    private static BookTheme applyColors(JsonObject o, BookTheme t) {
        for (ThemeSlot s : ThemeSlot.values()) {
            if (o.has(s.jsonKey)) {
                t = t.with(s, Colors.parseHex(GsonHelper.getAsString(o, s.jsonKey, ""), t.get(s)));
            }
        }
        // formato antigo: o subtítulo usava a cor das letras
        if (o.has(ThemeSlot.TEXT.jsonKey) && !o.has(ThemeSlot.SUBTITLE.jsonKey)) {
            t = t.with(ThemeSlot.SUBTITLE, t.get(ThemeSlot.TEXT));
        }
        return t;
    }
}
