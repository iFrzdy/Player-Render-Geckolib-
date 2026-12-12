package com.modid.client.mixin;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Permite saber de qué tipo es una FolderRepositorySource (recursos del cliente o datapacks del servidor),
 * para agregar nuestra carpeta solo al repositorio de paquetes de recursos.
 */
@Mixin(FolderRepositorySource.class)
public interface FolderRepositorySourceAccessor {
    @Accessor("packType")
    PackType playerrender$getPackType();
}