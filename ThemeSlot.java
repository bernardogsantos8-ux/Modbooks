package com.example.custombook.book;

/**
 * Cada "peça" colorível do livro. Para criar uma nova opção de cor basta acrescentar uma entrada aqui:
 * ela é gravada no NBT, enviada pela rede, lida do JSON e aparece no editor automaticamente.
 */
public enum ThemeSlot {
    COVER("cover", "cor_capa", "Capa",
            "Couro da capa. Vale para o item no inventário e para a moldura do livro aberto.", 0x8B1A1A),
    TRIM("trim", "cor_detalhe_capa", "Det. capa",
            "Friso e detalhes da capa (no inventário e no livro aberto).", 0xC9A227),
    PAGE("page", "cor_pagina", "Páginas",
            "Cor de fundo do papel das páginas.", 0xF1E3C0),
    TEXT("text", "cor_texto", "Letras",
            "Cor do texto corrido.", 0x3B2A14),
    TITLE("title", "cor_titulo", "Título",
            "Título do livro, mostrado acima dele.", 0xFFD700),
    SUBTITLE("subtitle", "cor_subtitulo", "Subtítulo",
            "Subtítulo de cada página.", 0x3B2A14),
    BORDER("border", "cor_borda", "Bordas",
            "Moldura das páginas e linha da dobra central.", 0xC9A227),
    ACCENT("accent", "cor_detalhes", "Detalhes",
            "Emblema com algarismo romano e divisores.", 0xC9A227),
    NAV("nav", "cor_navegacao", "Navegação",
            "Setas de virar página e contador (ex.: 1–2 de 6).", 0xC9A227),
    NUMBER("number", "cor_numeracao", "Numeração",
            "Número no rodapé de cada página.", 0x6B4E1A);

    public final String nbtKey;
    public final String jsonKey;
    public final String shortLabel;
    public final String help;
    public final int defaultColor;

    ThemeSlot(String nbtKey, String jsonKey, String shortLabel, String help, int defaultColor) {
        this.nbtKey = nbtKey;
        this.jsonKey = jsonKey;
        this.shortLabel = shortLabel;
        this.help = help;
        this.defaultColor = defaultColor;
    }
}
