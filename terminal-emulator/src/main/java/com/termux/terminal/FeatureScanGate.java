package com.termux.terminal;

/**
 * Single decision point for the two feature-gated per-row scans (spec 026 RF-5).
 *
 * <p>Both renderers already skipped URL fingerprinting and image placement scanning when the
 * corresponding preference was off. Routing those branches through this gate keeps that behaviour
 * and records it in {@link RenderMetrics}, so the gating is verifiable at runtime.</p>
 */
public final class FeatureScanGate {

    /**
     * Decide whether to scan a row for plain-text URLs, recording the scan when it runs.
     *
     * @param enabled Whether hyperlinks are enabled by preference.
     * @param metrics Diagnostics sink.
     * @return {@code true} when the caller should run the URL scan.
     */
    public boolean scanUrls(boolean enabled, RenderMetrics metrics) {
        if (!enabled) return false;
        metrics.onUrlScan();
        return true;
    }

    /**
     * Decide whether to scan a row for image placements, recording the scan when it runs.
     *
     * @param enabled Whether inline images are enabled by preference.
     * @param metrics Diagnostics sink.
     * @return {@code true} when the caller should run the placement scan.
     */
    public boolean scanPlacements(boolean enabled, RenderMetrics metrics) {
        if (!enabled) return false;
        metrics.onPlacementScan();
        return true;
    }
}
