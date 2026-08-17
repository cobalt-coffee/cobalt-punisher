package coffee.cobalt.punisher.api;

import org.bukkit.Bukkit;

public interface CobaltPunisherApi {

    static CobaltPunisherApi get() {
        return Bukkit.getServicesManager().load(CobaltPunisherApi.class);
    }
}
