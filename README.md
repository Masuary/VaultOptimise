# VaultOptimise

VaultOptimise is a server-side Forge mod for Vault Hunters servers. It focuses on reducing save spikes, controlling expensive mob AI, and giving admins safer ways to pause vault starts when the server is under load.

It has been tested on large Vault Hunters and Wold's Vaults servers, including heavily modified packs with hundreds of mods.

## Main Features

### Smooth Chunk Saving

VaultOptimise staggers chunk saves instead of letting large batches save at once.

- Tracks chunks that need saving.
- Schedules saves over time instead of all at once.
- Saves a configurable number of chunks per tick.
- Helps reduce recurring autosave lag spikes.

Relevant config:

```toml
chunkSaveDelay = 300
chunksPerTick = 10
```

### Background Data Saving

Saved data files are written through Minecraft's IO pool instead of blocking the server thread directly.

This targets heavy saved-data writes that can otherwise freeze the server during autosaves.

### Player Data Save Handling

VaultOptimise cancels repeated non-forced chunk save passes and saves player data separately in the background where possible.

This helps reduce the cost of regular save cycles on busy servers.

### Entity AI Control

Mob AI is disabled when mobs are not near players, then restored when players come close again.

Includes support for:

- Overworld mobs.
- Vault mobs.
- iSpawner mobs.
- Underground mob culling below a configurable Y level.
- Vault-specific activation radius.

Relevant config:

```toml
MobAIControl = true
ActivationRadius = 48.0
ActivationHeight = 10.0
VaultActivationRadius = 96.0
UndergroundCullYLevel = 40.0
```

### Extreme Mob Control

For larger servers, VaultOptimise can limit natural mob spawning to short nighttime waves.

This is intended for servers where constant natural mob spawning is a major MSPT cost.

Relevant config:

```toml
extremeMode = false
```

### Vault Lock

Admins can manually lock vaults during maintenance or high-risk moments.

Command:

```mcfunction
/vaultoptimise lockvaults
```

When locked:

- New vault portals cannot be opened.
- Crystals are not consumed when opening is blocked.
- New entries into inactive vault portals are blocked.
- Active vault portals can still be used by party members if the vault has already started.
- The lock state is saved across restarts.

### Vault TPS Guard

VaultOptimise can automatically pause new vault starts when server TPS drops below a configured threshold.

This feature is disabled by default.

Commands:

```mcfunction
/vaultoptimise vaulttpsguard status
/vaultoptimise vaulttpsguard enabled true
/vaultoptimise vaulttpsguard enabled false
/vaultoptimise vaulttpsguard threshold <tps>
```

When enabled:

- New vault portal opening is blocked if TPS is below the threshold.
- The crystal is not consumed.
- Players already inside vaults are not kicked.
- Party members can still join an already-started active vault.
- The enabled state and threshold are saved across restarts.

TPS source:

- Uses Spark TPS if Spark is installed.
- Falls back to Minecraft server tick timing if Spark is unavailable.
- TPS is capped at `20.0` for display and guard checks.

Example player message:

```text
Temporarily paused opening new vaults: server TPS is 15.80 below the 16.00 limit. Your crystal was not consumed.
```

### Server Lockdown

Lockdown kicks non-exempt players and blocks new logins until disabled.

Command:

```mcfunction
/vaultoptimise lockdown
```

Relevant config:

```toml
ExemptUsernames = ["Admin", "YourUsernameHere"]
```

### Crash Detection

VaultOptimise can send crash alerts and the latest crash report to a Discord webhook.

Relevant config:

```toml
webhookURL = ""
PingOnCrash = false
PingMention = "@everyone"
ServerName = ""
```

`PingMention` is sent before the alert when `PingOnCrash` is true. Use `<@USER_ID>` to ping one user or `<@&ROLE_ID>` for a role. Set `ServerName` to name the server in the alert, for example "Server crash detected on MAIN.", when several servers share one webhook.

### Safe Pterodactyl Shutdown

For Pterodactyl-hosted servers, VaultOptimise can terminate the Java process after Minecraft finishes saving all dimensions.

Relevant config:

```toml
pteroKill = false
```

### Vault Raid Effect Cleanup

Optionally removes raid-related effects from players when they leave a vault.

Relevant config:

```toml
VaultRaidEffect = false
```

## Admin Commands

```mcfunction
/vaultoptimise lockdown
/vaultoptimise lockvaults
/vaultoptimise vaulttpsguard status
/vaultoptimise vaulttpsguard enabled true|false
/vaultoptimise vaulttpsguard threshold <tps>
/vaultoptimise lag iteminfo
/vaultoptimise lag mobinfo
/vaultoptimise lag extrememode
```

Command notes:

- `lag iteminfo` reports item entity counts and top item-heavy chunks.
- `lag mobinfo` reports AI-on and AI-off mob counts.
- `lag extrememode` toggles the runtime extreme-mode flag after the feature has been started from config.

## Player FAQ: Vault TPS Guard

### What does the threshold mean?

The threshold is the minimum TPS required to start new vaults.

Example: if the threshold is `16.0`, new vaults can start at `16.0 TPS` or higher. If TPS drops below `16.0`, new vault starts are temporarily paused.

### What happens to my crystal?

If a new vault start is blocked, your crystal is not consumed. You can try again when TPS recovers.

### What if I am already inside a vault?

Nothing happens. VaultOptimise does not kick players out of active vaults.

### Can party members join an active vault?

Yes. Once the vault has started, party members can still enter through the active portal.

### Is the TPS guard enabled by default?

No. Admins must enable it with:

```mcfunction
/vaultoptimise vaulttpsguard enabled true
```

