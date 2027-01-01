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
import org.jetbrains.annotations.ApiStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hands {@link PunishmentIssuedEvent} and {@link PunishmentRevokedEvent} to your listeners, the same
 * way on Paper and Velocity. Listeners run synchronously on CobaltPunisher's database or Redis
 * thread, so keep them quick and switch to your server's scheduler before touching game state.
 * {@link BannedLoginAttemptEvent} and {@link MutedChatAttemptEvent} are posted only on the server
 * where the attempt happened, and the chat one runs on the thread Paper handles the chat on instead.
 * {@link PrePunishmentEvent} and {@link PrePunishmentRevokeEvent} are posted only on the server that
 * issues or lifts the punishment.
 */
public final class EventBus {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventBus.class);

    private final Map<Class<?>, List<Subscriber>> subscribers = new ConcurrentHashMap<>();

    /**
     * Subscribes every method annotated with {@link Subscribe} that the listener's own class
     * declares, private ones included. Methods inherited from a superclass are not looked at, apart
     * from the ones {@link CustomPunishment} brings along. The listener stays registered until {@link #unregister(Object)} or until CobaltPunisher disables.
     * On Paper it is also dropped when the plugin that loaded its class disables.
     *
     * @throws IllegalArgumentException if the class declares no {@link Subscribe} method, or one of
     *                                  them is static or doesn't take exactly one parameter. Nothing
     *                                  is registered then.
     */
    public void register(Object listener) {
        Class<?> type = listener.getClass();
        Map<Class<?>, List<Subscriber>> found = new HashMap<>();
        try {
            for (Class<?> declaring : listener instanceof CustomPunishment ? List.of(type, CustomPunishment.class) : List.of(type)) {
                MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(declaring, MethodHandles.lookup());
                for (Method method : declaring.getDeclaredMethods()) {
                    if (!method.isAnnotationPresent(Subscribe.class)) {
                        continue;
                    }
                    if (Modifier.isStatic(method.getModifiers()) || method.getParameterCount() != 1) {
                        throw new IllegalArgumentException("@Subscribe method " + method + " must be non-static and take exactly one parameter");
                    }

                    Class<?> paramType = method.getParameterTypes()[0];

                    if (!Event.class.isAssignableFrom(paramType) || Modifier.isAbstract(paramType.getModifiers())) {
                        throw new IllegalArgumentException("Method " + method.getName() + " is annotated with @Subscribe, but it's parameter is not a sub-class of Event");
                    }

                    MethodHandle handle = lookup.unreflect(method).bindTo(listener).asType(MethodType.methodType(void.class, Event.class));
                    found.computeIfAbsent(paramType, event -> new ArrayList<>()).add(new Subscriber(listener, handle));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException("CobaltPunisher can't access " + type.getName(), e);
        }

        // Velocity has its own @Subscribe, so importing the wrong one would otherwise register nothing without a word.
        if (found.isEmpty()) {
            throw new IllegalArgumentException(type.getName() + " declares no method annotated with " + Subscribe.class.getName());
        }
        found.forEach((event, list) -> subscribers.computeIfAbsent(event, key -> new CopyOnWriteArrayList<>()).addAll(list));
    }

    public void unregister(Object listener) {
        subscribers.values().forEach(list -> list.removeIf(subscriber -> subscriber.listener() == listener));
    }

    @ApiStatus.Internal
    public void unregisterAll(ClassLoader loader) {
        subscribers.values().forEach(list -> list.removeIf(subscriber -> subscriber.listener().getClass().getClassLoader() == loader));
    }

    @ApiStatus.Internal
    public void post(Event event) {
        for (Subscriber subscriber : subscribers.getOrDefault(event.getClass(), List.of())) {
            try {
                subscriber.handle().invokeExact(event);
            } catch (Throwable e) {
                LOGGER.error("{} failed to handle {}", subscriber.listener().getClass().getName(), event.getClass().getSimpleName(), e);
            }
        }
    }

    private record Subscriber(Object listener, MethodHandle handle) {
    }
}
