package com.dog.vaultoptimise.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;

public final class CommonConfig {

    public static final ForgeConfigSpec SPEC;
    public static final Values VALUES;

    static {
        Pair<Values, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Values::new);
        SPEC = specPair.getRight();
        VALUES = specPair.getLeft();
    }

    private CommonConfig() {
    }

    public static final class Values {

        public final ForgeConfigSpec.IntValue chunkSaveDelaySeconds;
        public final ForgeConfigSpec.IntValue chunksPerTick;
        public final ForgeConfigSpec.BooleanValue debugLogging;

        public final ForgeConfigSpec.BooleanValue mobAiControl;
        public final ForgeConfigSpec.DoubleValue activationRadius;
        public final ForgeConfigSpec.DoubleValue activationHeight;
        public final ForgeConfigSpec.DoubleValue vaultActivationRadius;
        public final ForgeConfigSpec.DoubleValue undergroundCullYLevel;
        public final ForgeConfigSpec.BooleanValue extremeMode;

        public final ForgeConfigSpec.ConfigValue<String> webhookUrl;
        public final ForgeConfigSpec.BooleanValue pingOnCrash;
        public final ForgeConfigSpec.ConfigValue<String> pingMention;
        public final ForgeConfigSpec.ConfigValue<String> crashServerName;

        public final ForgeConfigSpec.BooleanValue manualVaultLock;
        public final ForgeConfigSpec.BooleanValue tpsVaultGuard;
        public final ForgeConfigSpec.DoubleValue tpsVaultGuardThreshold;

        public final ForgeConfigSpec.BooleanValue vaultRaidEffect;
        public final ForgeConfigSpec.ConfigValue<List<String>> exemptUsernames;
        public final ForgeConfigSpec.BooleanValue pteroKill;

        Values(ForgeConfigSpec.Builder builder) {
            builder.push("Smooth Saving");
            builder.comment(" This feature staggers chunk saves over 5 minutes, saving 10+ per tick, ensuring smoother performance. This can not be disabled without uninstalling the mod.");
            builder.comment("Delay before your chunk is saved to disk. Defaults to 5 minutes // 300 seconds");
            chunkSaveDelaySeconds = builder.defineInRange("chunkSaveDelay", 300, 100, 3600);
            builder.comment("Amount of chunks to be saved per tick. You can increment this, but 10 is recommended; 5 minutes have 6000 ticks, which can save 60,000 chunks.");
            chunksPerTick = builder.defineInRange("chunksPerTick", 10, 5, 100);
            builder.comment("Enables debug logging. Intended for testing purposes, this will spam your console. Hard.");
            debugLogging = builder.define("debugLogging", false);
            builder.pop();

            builder.push("AI Control");
            mobAiControl = builder.comment(" Mob AI will be controlled to reduce entity lag.").define("MobAIControl", true);
            activationRadius = builder.comment("Distance that a player has to be before the AI is turned on (X and Z)")
                    .defineInRange("ActivationRadius", 48.0, 5.0, 500.0);
            activationHeight = builder.comment("Activation Radius but for the Y coordinate. Useful for caves.")
                    .defineInRange("ActivationHeight", 10.0, 5.0, 500.0);
            vaultActivationRadius = builder.comment("Activation radius for mobs in the vault.")
                    .defineInRange("VaultActivationRadius", 96.0, 48.0, 500.0);
            undergroundCullYLevel = builder.comment("Mobs spawning below this Y level without a nearby player will be cancelled. Set to -1 to disable.")
                    .defineInRange("UndergroundCullYLevel", 40.0, -1.0, 320.0);
            extremeMode = builder.comment(" This will DRASTICALLY improve your tps, at the cost of only allowing a wave of mobs to spawn at night time. This does not affect world generation mobs, or mob spawners.")
                    .define("extremeMode", false);
            builder.pop();

            builder.push("Crash Detection");
            webhookUrl = builder.comment(" Paste a Discord Webhook URL in order to enable crash detection. Logs will be sent directly to discord.")
                    .define("webhookURL", "");
            pingOnCrash = builder.comment(" Whether to send PingMention upon a crash (make your channel private..)")
                    .define("PingOnCrash", false);
            pingMention = builder.comment(" Mention sent when PingOnCrash is true. Use <@USER_ID> for one user, <@&ROLE_ID> for a role, or @everyone.")
                    .define("PingMention", "@everyone");
            crashServerName = builder.comment(" Optional server name included in crash alerts, so servers sharing a webhook can be told apart. Leave empty to omit.")
                    .define("ServerName", "");
            builder.pop();

            builder.push("Vault Lock");
            manualVaultLock = builder.comment(" Prevent players from opening or entering vaults when /vaultoptimise lockvaults is enabled.")
                    .define("manualVaultLock", false);
            tpsVaultGuard = builder.comment(" Automatically prevent players from opening or entering vaults when server TPS is below tpsVaultGuardThreshold.")
                    .define("tpsVaultGuard", false);
            tpsVaultGuardThreshold = builder.comment(" Server TPS threshold for tpsVaultGuard. If current TPS is below this value, vault opening and entry are blocked.")
                    .defineInRange("tpsVaultGuardThreshold", 16.0, 1.0, 20.0);
            builder.pop();

            builder.push("Other");
            vaultRaidEffect = builder.comment(" Remove raid effects from users upon leaving the vault").define("VaultRaidEffect", false);
            exemptUsernames = builder.comment(" List of users that will not be kicked during lockdown.")
                    .define("ExemptUsernames", new ArrayList<>(List.of("Admin", "YourUsernameHere")));
            pteroKill = builder.comment(" DEDICATED Pterodactyl only! Vault Hunter pterodactyl servers dont tend to fully shut down after the minecraft server does. This will make sure it does.").define("pteroKill", false);
            builder.pop();
        }
    }
}
