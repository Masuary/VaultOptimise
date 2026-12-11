package com.dog.vaultoptimise.mixin;

import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;

public class VaultOptimiseMixinPlugin implements IMixinConfigPlugin {

    private static final String ISPAWNER_MIXIN = "com.dog.vaultoptimise.mixin.SpawnerActionMixin";
    private static final String SURVIVAL_SPAWNER_MIXIN = "com.dog.vaultoptimise.mixin.SurvivalSpawnerTileEntityMixin";
    private static final String SURVIVAL_SPAWNER_CLASS = "iskallia/vault/block/entity/SurvivalSpawnerTileEntity.class";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (ISPAWNER_MIXIN.equals(mixinClassName)) {
            return isModLoaded("ispawner");
        }
        if (SURVIVAL_SPAWNER_MIXIN.equals(mixinClassName)) {
            return modHasResource("the_vault", SURVIVAL_SPAWNER_CLASS);
        }
        return true;
    }

    private static boolean isModLoaded(String modId) {
        LoadingModList loadingModList = LoadingModList.get();
        return loadingModList != null && loadingModList.getModFileById(modId) != null;
    }

    private static boolean modHasResource(String modId, String resourcePath) {
        LoadingModList loadingModList = LoadingModList.get();
        ModFileInfo modFile = loadingModList == null ? null : loadingModList.getModFileById(modId);
        return modFile != null && Files.exists(modFile.getFile().findResource(resourcePath));
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
