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
package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.CustomPunishment;

import java.util.List;

public final class TestPlugin {

    public static final class VoiceMute extends CustomPunishment {

        private final List<Object> received;

        public VoiceMute(final List<Object> received) {
            super("VOICE_MUTE");
            this.received = received;
        }

        @Override
        protected void onIssued(final PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class PrivateListener {

        private final List<Object> received;

        public PrivateListener(final List<Object> received) {
            this.received = received;
        }

        @Subscribe
        private void on(final PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class ThrowingListener {

        private final List<Object> received;

        public ThrowingListener(final List<Object> received) {
            this.received = received;
        }

        @Subscribe
        public void on(final PunishmentIssuedEvent event) {
            received.add(event);
            throw new IllegalStateException("listener failed");
        }
    }

    public static final class UnannotatedListener {

        private final List<Object> received;

        public UnannotatedListener(final List<Object> received) {
            this.received = received;
        }

        public void on(final PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class InvalidListener {

        private final List<Object> received;

        public InvalidListener(final List<Object> received) {
            this.received = received;
        }

        @Subscribe
        public void on(final PunishmentRevokedEvent event) {
            received.add(event);
        }

        @Subscribe
        public void on(final PunishmentRevokedEvent event, final String extra) {
            received.add(event);
        }
    }
}
