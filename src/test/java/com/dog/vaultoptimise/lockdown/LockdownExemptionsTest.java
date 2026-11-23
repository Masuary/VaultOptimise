package com.dog.vaultoptimise.lockdown;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LockdownExemptionsTest {

    private static final UUID LISTED_PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final UUID OTHER_PLAYER = UUID.fromString("853c80ef-3c37-49fd-aa49-938b674adae6");

    private final LockdownExemptions exemptions = LockdownExemptions.parse(List.of(LISTED_PLAYER.toString()));

    @Test
    void listedPlayerIsExempt() {
        assertTrue(exemptions.isExempt(LISTED_PLAYER, 0));
    }

    @Test
    void operatorsAtLevelTwoOrMoreAreExempt() {
        assertTrue(exemptions.isExempt(OTHER_PLAYER, 2));
        assertTrue(exemptions.isExempt(OTHER_PLAYER, 4));
    }

    @Test
    void otherPlayersAreNotExempt() {
        assertFalse(exemptions.isExempt(OTHER_PLAYER, 0));
        assertFalse(exemptions.isExempt(OTHER_PLAYER, 1));
    }

    @Test
    void namesAreNotAcceptedAsExemptions() {
        assertThrows(IllegalArgumentException.class, () -> LockdownExemptions.parse(List.of("Admin")));
        assertThrows(IllegalArgumentException.class, () -> LockdownExemptions.parse(List.of("069a79f444e94726a5befca90e38aaf5")));
    }
}
