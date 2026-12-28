/*
 * CobaltPunisher - a network-wide ban/mute/kick plugin for Minecraft
 * Copyright (C) 2026  Cobalt Coffee (Mio and Justus)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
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

    private static Punishment punishment(final PunishmentType type, final Instant revokedAt) {
        return new Punishment(1L, UUID.randomUUID(), null, type, "Voice abuse", "proxy", Instant.now(), null, revokedAt, null);
    }
}
