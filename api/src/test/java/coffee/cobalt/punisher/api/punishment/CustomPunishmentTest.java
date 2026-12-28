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

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentResyncEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomPunishmentTest {

    private static final UUID TARGET = UUID.randomUUID();

    // an unexpected extra lookup finds this empty and fails the test
    private final Deque<CompletableFuture<Optional<Punishment>>> lookups = new ArrayDeque<>();
    private final EventBus bus = new EventBus();
    private final List<Object> hooks = new ArrayList<>();
    private final CustomPunishment punishment = new CustomPunishment("VOICE_MUTE") {
        @Override
        protected void onIssued(final PunishmentIssuedEvent event) {
            hooks.add(event);
        }

        @Override
        protected void onRevoked(final PunishmentRevokedEvent event) {
            hooks.add(event);
        }
    };

    @BeforeEach
    void setUp() {
        CobaltPunisherApi.register((CobaltPunisherApi) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{CobaltPunisherApi.class},
                (proxy, method, args) -> lookups.remove()));
        bus.register(punishment);
    }

    @AfterEach
    void tearDown() {
        CobaltPunisherApi.unregister();
    }

    @Test
    void answersFalseUntilTheLookupFinishesThenCaches() {
        CompletableFuture<Optional<Punishment>> lookup = new CompletableFuture<>();
        lookups.add(lookup);

        assertFalse(punishment.isPunished(TARGET));
        lookup.complete(Optional.of(active("VOICE_MUTE")));

        assertTrue(punishment.isPunished(TARGET));
        assertTrue(punishment.isPunished(TARGET));
    }

    @Test
    void expiredPunishmentNoLongerCounts() {
        Punishment expired = new Punishment(1, TARGET, null, punishment.type(), "reason", "server", Instant.EPOCH, Instant.EPOCH.plusSeconds(1), null, null);
        lookups.add(CompletableFuture.completedFuture(Optional.of(expired)));

        assertFalse(punishment.isPunished(TARGET));
    }

    @Test
    void issuedEventMidLookupIsNotOverwrittenByTheOlderAnswer() {
        CompletableFuture<Optional<Punishment>> lookup = new CompletableFuture<>();
        lookups.add(lookup);
        assertFalse(punishment.isPunished(TARGET));

        PunishmentIssuedEvent issued = new PunishmentIssuedEvent(active("VOICE_MUTE"), "Steve", null);
        bus.post(issued);
        lookup.complete(Optional.empty());

        assertTrue(punishment.isPunished(TARGET));
        assertEquals(List.of(issued), hooks);
    }

    @Test
    void revokedEventLiftsIt() {
        lookups.add(CompletableFuture.completedFuture(Optional.of(active("VOICE_MUTE"))));
        assertTrue(punishment.isPunished(TARGET));

        PunishmentRevokedEvent revoked = new PunishmentRevokedEvent(active("VOICE_MUTE"), "Steve", null);
        bus.post(revoked);

        assertFalse(punishment.isPunished(TARGET));
        assertEquals(List.of(revoked), hooks);
    }

    @Test
    void eventsOfOtherTypesAreIgnored() {
        lookups.add(CompletableFuture.completedFuture(Optional.empty()));
        assertFalse(punishment.isPunished(TARGET));

        bus.post(new PunishmentIssuedEvent(active("FREEZE"), "Steve", null));

        assertFalse(punishment.isPunished(TARGET));
        assertEquals(List.of(), hooks);
    }

    @Test
    void failedLookupIsRetriedOnTheNextCall() {
        lookups.add(CompletableFuture.failedFuture(new IllegalStateException("database down")));
        lookups.add(CompletableFuture.completedFuture(Optional.of(active("VOICE_MUTE"))));

        assertFalse(punishment.isPunished(TARGET));
        assertTrue(punishment.isPunished(TARGET));
    }

    @Test
    void resyncLooksPlayersUpAgain() {
        lookups.add(CompletableFuture.completedFuture(Optional.of(active("VOICE_MUTE"))));
        lookups.add(CompletableFuture.completedFuture(Optional.empty()));
        assertTrue(punishment.isPunished(TARGET));

        bus.post(new PunishmentResyncEvent());

        assertFalse(punishment.isPunished(TARGET));
    }

    private static Punishment active(final String type) {
        return new Punishment(1, TARGET, null, new PunishmentType(type), "reason", "server", Instant.now(), null, null, null);
    }
}
