package gg.rl1.disguise.command;

import org.junit.Test;
import static org.junit.Assert.*;

public class DisguiseDiagnosticsTest {
    private static DisguiseDiagnostics report(boolean tabEnabled, boolean entityEnabled,
                                              int pending, int applied, int spawns, int skins,
                                              int urgent, long dropped, long displaced, boolean circuit,
                                              int retries, long exhausted, long rejected, int cooldown,
                                              long flushes, long pairs, long average, long peak,
                                              int deferred, long overflow) {
        return new DisguiseDiagnostics(tabEnabled, entityEnabled, pending, applied, spawns, skins,
                urgent, dropped, displaced, circuit, retries, exhausted, rejected, cooldown,
                flushes, pairs, average, peak, deferred, overflow);
    }

    @Test public void exposesQueueStateWithoutClaimingWorkingDisguises() {
        DisguiseDiagnostics stats = report(true, false, 4, 2, 8, 1, 0, 0, 0, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        assertTrue(stats.lines().get(0).contains("ON"));
        assertTrue(stats.lines().get(1).contains("OFF"));
        assertTrue(stats.lines().get(2).contains("4"));
        assertTrue(stats.lines().get(3).contains("8"));
        assertTrue(stats.lines().get(4).contains("do not prove"));
    }

    @Test public void exposesCriticalDropsAndCircuitBreaker() {
        DisguiseDiagnostics report = report(true, true, 12, 4, 2, 3, 5, 17L, 2L, true,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        assertTrue(report.lines().get(5).contains("5"));
        assertTrue(report.lines().get(6).contains("17"));
        assertTrue(report.lines().get(6).contains("2"));
        assertTrue(report.lines().get(7).contains("OPEN"));
    }

    @Test public void displaysRetryExhaustionAndCapacityFailures() {
        DisguiseDiagnostics report = report(true, true, 2, 1, 2, 0, 1, 0, 0, false,
                2, 7, 3, 0, 0, 0, 0, 0, 0, 0);
        assertTrue(report.lines().get(8).contains("Pending refresh retries: 2"));
        assertTrue(report.lines().get(8).contains("exhausted: 7"));
        assertTrue(report.lines().get(8).contains("capacity: 3"));
    }

    @Test public void showsMojangFailureCooldownWithoutMisrepresentingStatus() {
        DisguiseDiagnostics report = report(true, false, 1, 1, 0, 0, 0, 0, 0, false,
                0, 0, 0, 9, 0, 0, 0, 0, 0, 0);
        assertTrue(report.lines().get(9).contains("9"));
    }

    @Test public void showsMeasuredFlushCostAndPacketWork() {
        DisguiseDiagnostics report = report(true, true, 0, 2, 1, 0, 0, 0, 0, false,
                0, 0, 0, 0, 80, 120, 24, 100, 0, 0);
        assertTrue(report.lines().get(10).contains("80"));
        assertTrue(report.lines().get(10).contains("120"));
        assertTrue(report.lines().get(11).contains("24 / 100"));
    }

    @Test public void reportsDeferredCosmeticWorkAndOverflow() {
        DisguiseDiagnostics report = report(true, false, 2, 1, 0, 0, 0, 1, 0, false,
                0, 0, 0, 0, 10, 20, 30, 40, 7, 3);
        assertTrue(report.lines().get(12).contains("Deferred cosmetic pairs: 7"));
        assertTrue(report.lines().get(12).contains("overflow: 3"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesEntityWithoutTab() {
        report(false, true, 0, 0, 0, 0, 0, 0, 0, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesNegativeStats() {
        report(false, false, -1, 0, 0, 0, 0, 0, 0, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
