package com.dog.vaultoptimise;

import com.dog.vaultoptimise.ai.ExcludedEntityTypes;
import com.dog.vaultoptimise.ai.MobAiControl;
import com.dog.vaultoptimise.ai.SuppressedMobRelease;
import com.dog.vaultoptimise.config.CommonConfig;
import com.dog.vaultoptimise.crash.CrashAlerts;
import com.dog.vaultoptimise.shutdown.PterodactylShutdown;
import com.dog.vaultoptimise.spawning.ExtremeModeSpawning;
import com.dog.vaultoptimise.vault.VaultRaidEffectCleanup;
import com.mojang.logging.LogUtils;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

@Mod("vaultoptimise")
public class VaultOptimise {

    private static final Logger LOGGER = LogUtils.getLogger();

    public VaultOptimise() {
        MinecraftForge.EVENT_BUS.addListener(this::onServerStart);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC, "vaultoptimise-common.toml");
    }

    private void onServerStart(ServerStartingEvent event) {
        Path legacyServerConfig = event.getServer().getWorldPath(LevelResource.ROOT)
                .resolve("serverconfig/vaultoptimise-server.toml").toAbsolutePath().normalize();
        if (Files.exists(legacyServerConfig)) {
            throw new IllegalStateException("Legacy SERVER config " + legacyServerConfig + " is no longer read. Move its values into config/vaultoptimise-common.toml and delete the legacy file (Forge sends SERVER configs to every client).");
        }
        LOGGER.info("Loading Events!");

        CommonConfig.Values config = CommonConfig.VALUES;
        String webhookUrl = config.webhookUrl.get();
        if (CrashAlerts.isValidWebhookUrl(webhookUrl)) {
            MinecraftForge.EVENT_BUS.register(CrashAlerts.class);
            LOGGER.info("Crash Detection started");
        } else if (!webhookUrl.isBlank()) {
            LOGGER.warn("Crash Detection is off: webhookURL is not a https://discord.com/api/webhooks/<id>/<token> URL");
        }

        if (config.mobAiControl.get()) {
            MinecraftForge.EVENT_BUS.register(MobAiControl.class);
            ExcludedEntityTypes.warnAboutUnknownIds();
            LOGGER.info("Mob AI Control started");
        } else {
            MinecraftForge.EVENT_BUS.register(SuppressedMobRelease.class);
        }

        if (config.extremeMode.get()) {
            ExtremeModeSpawning.start(event.getServer());
            MinecraftForge.EVENT_BUS.register(ExtremeModeSpawning.class);
            LOGGER.info("Extreme Mob Control started");
        }

        if (config.vaultRaidEffect.get()) {
            MinecraftForge.EVENT_BUS.register(VaultRaidEffectCleanup.class);
            LOGGER.info("Vault Raid fix started");
        }

        if (config.pteroKill.get()) {
            LOGGER.info("Listening for server shutdown.");
            PterodactylShutdown.register();
        }
    }
}
