package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.CustomPunishment;

import java.util.List;

public final class TestPlugin {

    public static final class VoiceMute extends CustomPunishment {

        private final List<Object> received;

        public VoiceMute(List<Object> received) {
            super("VOICE_MUTE");
            this.received = received;
        }

        @Override
        protected void onIssued(PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class PrivateListener {

        private final List<Object> received;

        public PrivateListener(List<Object> received) {
            this.received = received;
        }

        @Subscribe
        private void on(PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class ThrowingListener {

        private final List<Object> received;

        public ThrowingListener(List<Object> received) {
            this.received = received;
        }

        @Subscribe
        public void on(PunishmentIssuedEvent event) {
            received.add(event);
            throw new IllegalStateException("listener failed");
        }
    }

    public static final class UnannotatedListener {

        private final List<Object> received;

        public UnannotatedListener(List<Object> received) {
            this.received = received;
        }

        public void on(PunishmentIssuedEvent event) {
            received.add(event);
        }
    }

    public static final class InvalidListener {

        private final List<Object> received;

        public InvalidListener(List<Object> received) {
            this.received = received;
        }

        @Subscribe
        public void on(PunishmentRevokedEvent event) {
            received.add(event);
        }

        @Subscribe
        public void on(PunishmentRevokedEvent event, String extra) {
            received.add(event);
        }
    }
}
