package com.example.custombook.client.screen;

import com.example.custombook.book.BookData;
import com.example.custombook.client.ImageManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

/** Tela de leitura. O desenho em si fica no {@link BookRenderer}, que usa o tema do livro. */
public class CustomBookScreen extends Screen {
    private final BookData book;
    private final Screen parent;   // se não for null, volta para ele ao fechar (usado no preview do editor)
    private BookRenderer renderer;
    private int spread = 0;        // 0 = páginas 1-2, 1 = páginas 3-4...

    public CustomBookScreen(BookData book) {
        this(book, null);
    }

    public CustomBookScreen(BookData book, Screen parent) {
        super(Component.literal(book.title()));
        this.book = book;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int pageH = Math.min(BookRenderer.PAGE_H_MAX, this.height - 88);
        int left = (this.width - BookRenderer.PAGE_W * 2) / 2;
        int top = (this.height - pageH) / 2;
        renderer = new BookRenderer(this.font, book);
        renderer.setBounds(left, top, pageH);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g); // fundo escurecido
        renderer.render(g, spread, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void turn(int dir) {
        int next = spread + dir;
        if (next < 0 || next >= renderer.totalSpreads()) return;
        spread = next;
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (renderer.overPrev(mx, my)) { turn(-1); return true; }
            if (renderer.overNext(mx, my)) { turn(1); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        turn(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            turn(-1); return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(1); return true;
        }
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (parent != null && this.minecraft != null) {
            this.minecraft.setScreen(parent);
        } else {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        ImageManager.clearCache();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
