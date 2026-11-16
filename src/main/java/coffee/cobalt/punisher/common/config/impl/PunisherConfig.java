package coffee.cobalt.punisher.common.config.impl;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class PunisherConfig {

    @Comment({
            "Name this server reports when a punishment is issued.",
            "Keep it unique per backend; the proxy usually stays on \"proxy\"."
    })
    private String serverName = "unknown";

    @Comment({
            "",
            "Whether punishments issued here are announced to everyone.",
            "Staff with the cobaltpunisher.notify permission hear about them either way."
    })
    private boolean broadcastPunishments = true;

    @Comment({
            "",
            "Only read by the proxy: how many milliseconds a banned player stays connected before being disconnected.",
            "Gives a backend plugin time to show them something when the ban lands, 0 disconnects right away."
    })
    private long banDisconnectDelayMillis = 0L;
}
