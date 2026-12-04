package com.example.custombook.client;

import com.example.custombook.CustomBookMod;
import com.example.custombook.item.CustomBookItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CustomBookMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    /** Tinge a textura do livro com a cor da capa guardada no NBT (tintindex 0 do item/generated). */
    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 0) return -1;
            CompoundTag tag = stack.getTag();
            return tag != null && tag.contains(CustomBookItem.NBT_COVER) ? tag.getInt(CustomBookItem.NBT_COVER) : 0xFFFFFF;
        }, CustomBookMod.CUSTOM_BOOK.get());
    }
}
