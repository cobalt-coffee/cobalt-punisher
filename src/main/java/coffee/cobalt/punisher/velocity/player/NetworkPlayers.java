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
package coffee.cobalt.punisher.velocity.player;

import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.common.redis.RedisConnection;
import coffee.cobalt.punisher.velocity.CobaltPunisherVelocity;
import com.google.gson.Gson;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.params.SetParams;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class NetworkPlayers {

    private static final Logger LOGGER = LoggerFactory.getLogger(NetworkPlayers.class);

    private final ProxyServer proxy;
    private final RedisConnection redis;
    private final CobaltPunisherVelocity plugin;

    private final String id = UUID.randomUUID().toString();
    private final Gson gson = new Gson();

    private volatile List<KnownPlayer> remote = List.of();
    private ScheduledTask task;

    public void start() {
        task = proxy.getScheduler().buildTask(plugin, this::sync).repeat(5L, TimeUnit.SECONDS).schedule();
    }

    private void sync() {
        try {
            final RedisClient client = redis.getClient();
            final List<KnownPlayer> local = proxy.getAllPlayers().stream()
                    .map(player -> new KnownPlayer(player.getUniqueId(), player.getUsername()))
                    .toList();

            client.set("cobalt-punisher:online:" + id, gson.toJson(local), SetParams.setParams().ex(15L));
            client.sadd("cobalt-punisher:proxies", id);

            final List<String> others = client.smembers("cobalt-punisher:proxies").stream()
                    .filter(other -> !other.equals(id))
                    .toList();

            if (others.isEmpty()) {
                remote = List.of();
                return;
            }

            final List<String> values = client.mget(others.stream().map(other -> "cobalt-punisher:online:" + other).toArray(String[]::new));
            final List<KnownPlayer> players = new ArrayList<>();
            for (int i = 0; i < others.size(); i++) {
                if (values.get(i) == null) {
                    client.srem("cobalt-punisher:proxies", others.get(i));
                } else {
                    players.addAll(Arrays.asList(gson.fromJson(values.get(i), KnownPlayer[].class)));
                }
            }
            remote = List.copyOf(players);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not sync the players of the other proxies, suggesting this proxy's players only", exception);
            remote = List.of();
        }
    }

    public List<String> names() {
        return Stream.concat(proxy.getAllPlayers().stream().map(Player::getUsername), remote.stream().map(KnownPlayer::name))
                .distinct()
                .toList();
    }

    public Optional<KnownPlayer> find(String name) {
        return proxy.getPlayer(name)
                .map(player -> new KnownPlayer(player.getUniqueId(), player.getUsername()))
                .or(() -> remote.stream().filter(player -> player.name().equalsIgnoreCase(name)).findFirst());
    }

    public void close() {
        if (task != null) {
            task.cancel();
        }

        try {
            redis.getClient().del("cobalt-punisher:online:" + id);
            redis.getClient().srem("cobalt-punisher:proxies", id);
        } catch (RuntimeException exception) {
            LOGGER.error("Could not remove this proxy's players from Redis, the other proxies keep suggesting them until the key expires", exception);
        }
    }
}
