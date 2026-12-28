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

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventBusTest {

    private final EventBus bus = new EventBus();
    private final ClassLoader plugin = new PluginClassLoader();

    @Test
    void privateSubscribeMethodFromAnotherClassLoaderReceivesOnlyItsEvent() throws Exception {
        List<Object> received = new ArrayList<>();
        Object listener = listener(plugin, TestPlugin.PrivateListener.class, received);
        assertNotSame(EventBus.class.getClassLoader(), listener.getClass().getClassLoader());
        bus.register(listener);

        PunishmentIssuedEvent issued = new PunishmentIssuedEvent(null, "Steve", null);
        bus.post(new PunishmentRevokedEvent(null, "Steve", null));
        bus.post(issued);

        assertEquals(List.of(issued), received);
    }

    @Test
    void throwingListenerDoesNotStopTheNextOne() throws Exception {
        List<Object> thrower = new ArrayList<>();
        List<Object> next = new ArrayList<>();
        bus.register(listener(plugin, TestPlugin.ThrowingListener.class, thrower));
        bus.register(listener(plugin, TestPlugin.PrivateListener.class, next));

        PunishmentIssuedEvent issued = new PunishmentIssuedEvent(null, "Steve", null);
        bus.post(issued);

        assertEquals(List.of(issued), thrower);
        assertEquals(List.of(issued), next);
    }

    @Test
    void unregisteredListenerReceivesNothingMore() throws Exception {
        List<Object> received = new ArrayList<>();
        Object listener = listener(plugin, TestPlugin.PrivateListener.class, received);
        bus.register(listener);

        PunishmentIssuedEvent before = new PunishmentIssuedEvent(null, "Steve", null);
        bus.post(before);
        bus.unregister(listener);
        bus.post(new PunishmentIssuedEvent(null, "Steve", null));

        assertEquals(List.of(before), received);
    }

    @Test
    void listenerWithoutSubscribeMethodIsRejected() throws Exception {
        Object listener = listener(plugin, TestPlugin.UnannotatedListener.class, new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () -> bus.register(listener));
    }

    @Test
    void listenerWithInvalidSubscribeMethodIsRejectedWhole() throws Exception {
        List<Object> received = new ArrayList<>();
        Object listener = listener(plugin, TestPlugin.InvalidListener.class, received);

        assertThrows(IllegalArgumentException.class, () -> bus.register(listener));
        bus.post(new PunishmentRevokedEvent(null, "Steve", null));

        assertEquals(List.of(), received);
    }

    @Test
    void unregisterAllRemovesOnlyThatClassLoadersListeners() throws Exception {
        ClassLoader pluginA = new PluginClassLoader();
        ClassLoader pluginB = new PluginClassLoader();
        List<Object> receivedA = new ArrayList<>();
        List<Object> receivedB = new ArrayList<>();
        bus.register(listener(pluginA, TestPlugin.PrivateListener.class, receivedA));
        bus.register(listener(pluginB, TestPlugin.PrivateListener.class, receivedB));

        PunishmentIssuedEvent before = new PunishmentIssuedEvent(null, "Steve", null);
        bus.post(before);
        bus.unregisterAll(pluginA);
        PunishmentIssuedEvent after = new PunishmentIssuedEvent(null, "Steve", null);
        bus.post(after);

        assertEquals(List.of(before), receivedA);
        assertEquals(List.of(before, after), receivedB);
    }

    @Test
    void customPunishmentFromAnotherClassLoaderHearsItsTypeAndLeavesWithItsPlugin() throws Exception {
        List<Object> received = new ArrayList<>();
        bus.register(listener(plugin, TestPlugin.VoiceMute.class, received));

        PunishmentIssuedEvent voiceMute = issued("VOICE_MUTE");
        bus.post(issued("FREEZE"));
        bus.post(voiceMute);
        bus.unregisterAll(plugin);
        bus.post(issued("VOICE_MUTE"));

        assertEquals(List.of(voiceMute), received);
    }

    private static PunishmentIssuedEvent issued(final String type) {
        return new PunishmentIssuedEvent(new Punishment(1, UUID.randomUUID(), null, new PunishmentType(type), "reason", "server", Instant.now(), null, null, null), "Steve", null);
    }

    private static Object listener(final ClassLoader plugin, final Class<?> fixture, final List<Object> received) throws ReflectiveOperationException {
        return plugin.loadClass(fixture.getName()).getConstructor(List.class).newInstance(received);
    }

    /**
     * Plays the role of a plugin's own class loader, defining the {@link TestPlugin} fixtures itself and sharing the API with the parent.
     */
    private static final class PluginClassLoader extends URLClassLoader {

        PluginClassLoader() {
            super(new URL[]{EventBusTest.class.getProtectionDomain().getCodeSource().getLocation()}, EventBusTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith(TestPlugin.class.getName())) {
                return super.loadClass(name, resolve);
            }
            Class<?> loaded = findLoadedClass(name);
            return loaded != null ? loaded : findClass(name);
        }
    }
}
