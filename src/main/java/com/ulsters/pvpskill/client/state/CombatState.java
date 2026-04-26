package com.ulsters.pvpskill.client.state;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class CombatState {
    private static final long CPS_WINDOW_MS = 1000L;
    private static final long COMBO_TIMEOUT_MS = 2500L;
    private static final long HIT_MARKER_DURATION_MS = 250L;
    private final Deque<Long> leftClicks = new ArrayDeque<Long>();
    private final Deque<Long> rightClicks = new ArrayDeque<Long>();
    private UUID comboTarget;
    private int combo;
    private long lastHitMs;
    private long lastDamageTakenMs;
    private long lastHitMarkerMs;
    private double lastReach = -1.0;

    public void onLeftClick() {
        this.leftClicks.addLast(System.currentTimeMillis());
    }

    public void onRightClick() {
        this.rightClicks.addLast(System.currentTimeMillis());
    }

    public int leftCps() {
        return this.countWithin(this.leftClicks, 1000L);
    }

    public int rightCps() {
        return this.countWithin(this.rightClicks, 1000L);
    }

    private int countWithin(Deque<Long> q, long windowMs) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > windowMs) {
            q.pollFirst();
        }
        return q.size();
    }

    public void recordHit(UUID targetUuid, double reachBlocks) {
        long now = System.currentTimeMillis();
        if (targetUuid != null && targetUuid.equals(this.comboTarget) && now - this.lastHitMs < 2500L) {
            ++this.combo;
        } else {
            this.combo = 1;
            this.comboTarget = targetUuid;
        }
        this.lastHitMs = now;
        this.lastReach = reachBlocks;
        this.lastHitMarkerMs = now;
    }

    public void recordDamageTaken() {
        this.lastDamageTakenMs = System.currentTimeMillis();
    }

    public int combo() {
        if (System.currentTimeMillis() - this.lastHitMs > 2500L) {
            return 0;
        }
        return this.combo;
    }

    public boolean shouldDrawHitMarker() {
        return System.currentTimeMillis() - this.lastHitMarkerMs < 250L;
    }

    public double lastReach() {
        return this.lastReach;
    }
}

