package com.dog.vaultoptimise.ai;

/**
 * Decides whether AI control freezes or releases a mob. Only mobs carrying VaultOptimise's own marker are ever
 * released, so a mob that already had NoAI (a display mob, a set-piece NPC) stays frozen.
 */
public final class AiSuppression {

    public enum Action {
        NONE,
        FREEZE,
        RELEASE
    }

    private AiSuppression() {
    }

    public static Action decide(boolean excluded, boolean noAi, boolean suppressedByVaultOptimise, boolean playerNearby) {
        if (excluded || playerNearby) {
            return suppressedByVaultOptimise ? Action.RELEASE : Action.NONE;
        }
        return noAi ? Action.NONE : Action.FREEZE;
    }
}
