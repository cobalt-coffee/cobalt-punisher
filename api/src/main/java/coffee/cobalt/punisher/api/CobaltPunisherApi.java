package coffee.cobalt.punisher.api;

import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

// Futures complete on CobaltPunisher's database threads: never join() them on the main thread.
public interface CobaltPunisherApi {

    static CobaltPunisherApi get() {
        CobaltPunisherApi api = Holder.instance;
        if (api == null) {
            throw new IllegalStateException("CobaltPunisher is not enabled");
        }
        return api;
    }

    @ApiStatus.Internal
    static void register(CobaltPunisherApi api) {
        Holder.instance = api;
    }

    @ApiStatus.Internal
    static void unregister() {
        Holder.instance = null;
    }

    // The reason must be one of reasons(type); a null issuer means console. Returns the punishment already in force, if any.
    CompletableFuture<PunishResult> punish(UUID target, @Nullable UUID issuer, PunishmentType type, String reason);

    CompletableFuture<Optional<Punishment>> revoke(UUID target, PunishmentType type, @Nullable UUID revoker);

    CompletableFuture<Optional<Punishment>> activePunishment(UUID target, PunishmentType type);

    CompletableFuture<List<Punishment>> activePunishments(UUID target);

    CompletableFuture<List<Punishment>> history(UUID target);

    // Only knows players who joined through the proxy at least once.
    CompletableFuture<Optional<KnownPlayer>> findPlayer(String name);

    CompletableFuture<Map<UUID, String>> playerNames(Collection<UUID> uuids);

    List<String> reasons(PunishmentType type);

    @ApiStatus.Internal
    final class Holder {

        private static volatile @Nullable CobaltPunisherApi instance;

        private Holder() {
        }
    }
}
