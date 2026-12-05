package com.example.custombook.book;

import java.util.List;

/** Modelos prontos de aparência. São só ponto de partida: depois de aplicar, qualquer cor pode ser alterada. */
public final class ThemePresets {
    public record Preset(String name, String description, BookTheme theme) {}

    // Ordem: capa, detalhe da capa, páginas, letras, título, subtítulo, bordas, detalhes, navegação, numeração
    public static final List<Preset> ALL = List.of(
            new Preset("Clássico", "Couro vermelho com detalhes dourados e pergaminho claro.",
                    BookTheme.DEFAULT),
            new Preset("Pesadelo", "Escuro, avermelhado e dourado. Páginas quase negras.",
                    BookTheme.of(0x3A0B0B, 0xC9A227, 0x241214, 0xE6D3B3, 0xD4AF37,
                            0xD9453A, 0x7A1818, 0xC9A227, 0xC9A227, 0xA88A3C)),
            new Preset("Caos", "Roxo profundo com ciano e rosa neon.",
                    BookTheme.of(0x2B1055, 0x00E5FF, 0x120B24, 0xE0E0FF, 0xFF2E88,
                            0x00E5FF, 0x7B2CBF, 0xFF2E88, 0x00E5FF, 0x9D4EDD)),
            new Preset("Criativ.", "Criatividade: cores vivas, verde, amarelo e coral.",
                    BookTheme.of(0x1F8A70, 0xFFD23F, 0xFFF8E7, 0x2B2D42, 0xEE6C4D,
                            0x1F8A70, 0xFFD23F, 0xEE6C4D, 0x1F8A70, 0x3D5A80)),
            new Preset("Antigo", "Manuscrito: couro marrom e papel envelhecido.",
                    BookTheme.of(0x5C3A21, 0x8C6A3F, 0xE8D8B0, 0x2E2A24, 0xE8D8B0,
                            0x7A4B2A, 0x8C6A3F, 0x7A4B2A, 0x5C3A21, 0x6E5A3A)),
            new Preset("Oceano", "Azul profundo com tons de gelo.",
                    BookTheme.of(0x0B3C5D, 0x9AD1D4, 0xE3F2F7, 0x10253A, 0x9AD1D4,
                            0x0B3C5D, 0x328CC1, 0x328CC1, 0x9AD1D4, 0x1D6A96))
    );

    private ThemePresets() {}
}
