package coffee.cobalt.punisher.api.event;

import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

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

    private static Object listener(ClassLoader plugin, Class<?> fixture, List<Object> received) throws ReflectiveOperationException {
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
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith(TestPlugin.class.getName())) {
                return super.loadClass(name, resolve);
            }
            Class<?> loaded = findLoadedClass(name);
            return loaded != null ? loaded : findClass(name);
        }
    }
}
