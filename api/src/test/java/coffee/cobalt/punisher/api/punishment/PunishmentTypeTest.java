package coffee.cobalt.punisher.api.punishment;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PunishmentTypeTest {

    @Test
    void sameNameIsTheSameTypeAndPrintsAsTheName() {
        assertEquals(PunishmentType.BAN, new PunishmentType("BAN"));
        assertEquals("BAN", new PunishmentType("BAN").toString());
    }

    @Test
    void malformedNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PunishmentType("voice_mute"));
        assertThrows(IllegalArgumentException.class, () -> new PunishmentType(""));
        assertThrows(IllegalArgumentException.class, () -> new PunishmentType("ABCDEFGHIJKLMNOPQ"));
    }

    @Test
    void sixteenCharacterNameIsAccepted() {
        assertEquals("ABCDEFGHIJKLMNOP", new PunishmentType("ABCDEFGHIJKLMNOP").name());
    }

    @Test
    void customTypeIsActiveUntilLifted() {
        assertTrue(punishment(new PunishmentType("VOICE_MUTE"), null).isActive());
        assertFalse(punishment(new PunishmentType("VOICE_MUTE"), Instant.now()).isActive());
    }

    @Test
    void kickBuiltFromItsNameIsNeverActive() {
        assertFalse(punishment(new PunishmentType("KICK"), null).isActive());
    }

    private static Punishment punishment(PunishmentType type, Instant revokedAt) {
        return new Punishment(1L, UUID.randomUUID(), null, type, "Voice abuse", "proxy", Instant.now(), null, revokedAt, null);
    }
}
