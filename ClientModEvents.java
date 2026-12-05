package com.example.custombook.client;

import com.example.custombook.CustomBookMod;
import com.example.custombook.book.ThemeSlot;
import com.example.custombook.item.CustomBookItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CustomBookMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    /**
     * O ícone tem 3 camadas (capa, friso, páginas), cada uma tingida com a cor exata escolhida no tema.
     * Assim o inventário e o livro aberto usam as mesmas cores.
     */
    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            CompoundTag tag = stack.getTag();
            return switch (tintIndex) {
                case 0 -> iconColor(tag, CustomBookItem.NBT_COVER, ThemeSlot.COVER);
                case 1 -> iconColor(tag, CustomBookItem.NBT_TRIM, ThemeSlot.TRIM);
                case 2 -> iconColor(tag, CustomBookItem.NBT_PAGE, ThemeSlot.PAGE);
                default -> -1;
            };
        }, CustomBookMod.CUSTOM_BOOK.get());
    }

    private static int iconColor(CompoundTag tag, String key, ThemeSlot slot) {
        if (tag != null) {
            if (tag.contains(key)) return tag.getInt(key);
            // livros salvos na versão anterior não tinham PageColor, mas guardavam "Page"
            if (slot == ThemeSlot.PAGE && tag.contains("Custom", Tag.TAG_COMPOUND)) {
                CompoundTag c = tag.getCompound("Custom");
                if (c.contains("Page")) return c.getInt("Page");
            }
        }
        return slot.defaultColor;
    }
}
