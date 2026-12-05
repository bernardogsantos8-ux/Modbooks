package com.example.custombook.book;

/** Uma página: capítulo romano (opcional), subtítulo (opcional), texto e imagem (nome do .png, opcional). */
public record BookPage(String roman, String subtitle, String text, String image) {}
