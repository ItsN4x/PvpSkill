package com.ulsters.pvpskill.client.state;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/**
 * Tracks short-term combat metrics: clicks per second (left/right) and a hit combo on
 * the most recently attacked entity.
 * <p>
 * Single-instance, owned by {@code PvpSkillClient}. All methods are intended to be called
 * from the client thread.
 */
public final class CombatState {
	private static final long CPS_WINDOW_MS = 1000;
	private static final long COMBO_TIMEOUT_MS = 2500;
	private static final long HIT_MARKER_DURATION_MS = 250;

	private final Deque<Long> leftClicks = new ArrayDeque<>();
	private final Deque<Long> rightClicks = new ArrayDeque<>();

	private UUID comboTarget;
	private int combo;
	private long lastHitMs;
	private long lastDamageTakenMs;
	private long lastHitMarkerMs;

	private double lastReach = -1;

	public void onLeftClick() {
		leftClicks.addLast(System.currentTimeMillis());
	}

	public void onRightClick() {
		rightClicks.addLast(System.currentTimeMillis());
	}

	public int leftCps() {
		return countWithin(leftClicks, CPS_WINDOW_MS);
	}

	public int rightCps() {
		return countWithin(rightClicks, CPS_WINDOW_MS);
	}

	private int countWithin(Deque<Long> q, long windowMs) {
		long now = System.currentTimeMillis();
		while (!q.isEmpty() && now - q.peekFirst() > windowMs) q.pollFirst();
		return q.size();
	}

	public void recordHit(UUID targetUuid, double reachBlocks) {
		long now = System.currentTimeMillis();
		if (targetUuid != null && targetUuid.equals(comboTarget) && now - lastHitMs < COMBO_TIMEOUT_MS) {
			combo++;
		} else {
			combo = 1;
			comboTarget = targetUuid;
		}
		lastHitMs = now;
		lastReach = reachBlocks;
		lastHitMarkerMs = now;
	}

	public void recordDamageTaken() {
		lastDamageTakenMs = System.currentTimeMillis();
		// Taking damage breaks the combo "fairness" — leave it; let the timeout handle it
	}

	public int combo() {
		if (System.currentTimeMillis() - lastHitMs > COMBO_TIMEOUT_MS) return 0;
		return combo;
	}

	public boolean shouldDrawHitMarker() {
		return System.currentTimeMillis() - lastHitMarkerMs < HIT_MARKER_DURATION_MS;
	}

	public double lastReach() {
		return lastReach;
	}
}
