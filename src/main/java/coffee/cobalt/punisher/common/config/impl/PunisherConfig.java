package coffee.cobalt.punisher.common.config.impl;

import coffee.cobalt.punisher.common.config.ConfigurationFile;
import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;

@Getter
@Configuration
@ConfigurationFile("config.yml")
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
}
