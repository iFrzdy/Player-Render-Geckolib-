package com.modid.client.mixin;

import com.google.common.collect.ImmutableSet;
import com.modid.client.ModelsPackSource;
import java.util.Set;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    /**
     * Al crearse un repositorio de paquetes, si es el de RECURSOS del cliente (el que tiene la carpeta resourcepacks),
     * se le agrega nuestra fuente. Los repositorios de datapacks (SERVER_DATA) no se tocan.
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void playerrender$addModelsPack(RepositorySource[] ignored, CallbackInfo ci) {
        boolean clientResources = false;

        for (RepositorySource source : this.sources) {
            if (source instanceof FolderRepositorySource folder
                    && ((FolderRepositorySourceAccessor) folder).playerrender$getPackType() == PackType.CLIENT_RESOURCES) {
                clientResources = true;
                break;
            }
        }

        if (clientResources) {
            this.sources = ImmutableSet.<RepositorySource>builder().addAll(this.sources).add(new ModelsPackSource()).build();
        }
    }
}