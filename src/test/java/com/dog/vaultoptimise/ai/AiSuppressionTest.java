package com.dog.vaultoptimise.ai;

import org.junit.jupiter.api.Test;

import static com.dog.vaultoptimise.ai.AiSuppression.Action.FREEZE;
import static com.dog.vaultoptimise.ai.AiSuppression.Action.NONE;
import static com.dog.vaultoptimise.ai.AiSuppression.Action.RELEASE;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AiSuppressionTest {

    @Test
    void freezesAnActiveMobWithNoPlayerNearby() {
        assertEquals(FREEZE, AiSuppression.decide(false, false, false, false));
    }

    @Test
    void releasesItsOwnFrozenMobWhenAPlayerComesNear() {
        assertEquals(RELEASE, AiSuppression.decide(false, true, true, true));
    }

    @Test
    void neverReleasesAMobThatWasFrozenBySomethingElse() {
        assertEquals(NONE, AiSuppression.decide(false, true, false, true));
        assertEquals(NONE, AiSuppression.decide(false, true, false, false));
    }

    @Test
    void keepsItsOwnFrozenMobFrozenWhileNoPlayerIsNear() {
        assertEquals(NONE, AiSuppression.decide(false, true, true, false));
    }

    @Test
    void excludedMobIsReleasedOnlyWhenVaultOptimiseFroze_it() {
        assertEquals(RELEASE, AiSuppression.decide(true, true, true, false));
        assertEquals(NONE, AiSuppression.decide(true, true, false, false));
        assertEquals(NONE, AiSuppression.decide(true, false, false, false));
    }

    @Test
    void leavesAnActiveMobAloneWhileAPlayerIsNear() {
        assertEquals(NONE, AiSuppression.decide(false, false, false, true));
    }
}
