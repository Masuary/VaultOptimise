package com.dog.vaultoptimise.lockdown;

import com.dog.vaultoptimise.config.ConfigEntryValidation;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class LockdownExemptions {

    public static final int EXEMPT_PERMISSION_LEVEL = 2;

    private final Set<UUID> exemptPlayerIds;

    private LockdownExemptions(Set<UUID> exemptPlayerIds) {
        this.exemptPlayerIds = Set.copyOf(exemptPlayerIds);
    }

    public static LockdownExemptions parse(List<? extends String> dashedUuids) {
        return new LockdownExemptions(dashedUuids.stream()
                .map(ConfigEntryValidation::parseDashedUuid)
                .collect(Collectors.toSet()));
    }

    public boolean isExempt(UUID playerId, int permissionLevel) {
        return permissionLevel >= EXEMPT_PERMISSION_LEVEL || exemptPlayerIds.contains(playerId);
    }
}
