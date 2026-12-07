package me.roinujnosde.titansbattle.playerdata;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerEventEligibilityServiceTest {

    @Test
    void acceptsPlayersRegisteredAtLeastThreeDaysAgo() {
        Instant now = Instant.parse("2026-06-03T12:00:00Z");

        assertTrue(PlayerEventEligibilityService.isRegisteredLongEnough(
                Instant.parse("2026-05-31T12:00:00Z"), now));
    }

    @Test
    void rejectsPlayersRegisteredLessThanThreeDaysAgo() {
        Instant now = Instant.parse("2026-06-03T12:00:00Z");

        assertFalse(PlayerEventEligibilityService.isRegisteredLongEnough(
                Instant.parse("2026-05-31T12:00:01Z"), now));
    }
}
