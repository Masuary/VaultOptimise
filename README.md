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
- Autosave and `/save-all` without `flush` skip chunks while it is on; `/save-all flush` and server stop save everything.

Relevant config:

```toml
smoothChunkSaving = true
chunkSaveDelay = 300
chunksPerTick = 10
```

Set `smoothChunkSaving = false` for vanilla chunk saving (dirty chunks saved in spare tick time and at every autosave).

Player data and saved-data files (`world/data/*.dat`) are saved by vanilla, synchronously, at every autosave.

### Entity AI Control

Mob AI is disabled when mobs are not near players, then restored when players come close again.

Includes support for:

- Overworld mobs.
- Vault mobs.
- iSpawner mobs.
- Underground mob culling below a configurable Y level.
- Vault-specific activation radius.

AI control only releases mobs it froze itself (it marks them with `vaultoptimise:ai_suppressed` in the mob's ForgeData). A mob that already had `NoAI` for another reason, such as a display mob or a set-piece NPC, stays frozen. Mobs saved by VaultOptimise 1.4.x are migrated when they load. When `MobAIControl` is turned off, the mobs it froze get their AI back as they load.

Entity types and entity type tags in `aiControlExcludedEntities` are never frozen or culled. `/vaultoptimise ai status` shows, for the mob you look at (or a named entity), whether it is frozen, by whom, and why.

The underground cull only removes freshly spawning mobs: mobs loaded from disk, tamed, named and persistent mobs are never culled. It is off by default.

Relevant config:

```toml
MobAIControl = true
ActivationRadius = 48.0
ActivationHeight = 10.0
VaultActivationRadius = 96.0
UndergroundCullYLevel = -1.0
aiControlExcludedEntities = ["taterzens:npc", "yungscavebiomes:sand_snapper"]
```

### Extreme Mob Control

For larger servers, VaultOptimise can limit natural mob spawning to a 5-second wave at the start of each night.

This is intended for servers where constant natural mob spawning is a major MSPT cost. It runs from the server tick and keeps `doMobSpawning` false between waves while it is active; switching it off with `/vaultoptimise lag extrememode` or stopping the server sets `doMobSpawning` back to true.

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

Lockdown kicks non-exempt players and refuses new logins until disabled. Refused players are turned away at the login check, before any player data is loaded. Operators (permission level 2 or higher) and the players in `lockdownExemptUuids` are exempt. The lockdown state is kept in the config, so it survives a restart.

Command:

```mcfunction
/vaultoptimise lockdown
```

Relevant config:

```toml
lockdownEnabled = false
lockdownExemptUuids = ["069a79f4-44e9-4726-a5be-fca90e38aaf5"]
```

### Crash Detection

VaultOptimise can send crash alerts and the latest crash report to a Discord webhook. It is off by default (empty `webhookURL`); a non-empty URL that is not a Discord webhook URL logs a warning at start.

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
/vaultoptimise ai status [entity]
```

Command notes:

- `lag iteminfo` reports item entity counts and top item-heavy chunks in the overworld (players only).
- `lag mobinfo` reports mobs with AI on, mobs frozen by AI control, and iSpawner mobs.
- `lag extrememode` toggles extreme mode after it has been started from config.
- `ai status` describes the mob you look at (within 16 blocks), or the named entity, for AI control.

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

