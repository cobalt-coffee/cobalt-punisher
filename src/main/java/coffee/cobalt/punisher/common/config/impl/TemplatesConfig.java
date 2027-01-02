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
package coffee.cobalt.punisher.common.config.impl;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.util.TimeUtil;
import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import de.exlll.configlib.PostProcess;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class TemplatesConfig {

    @Comment({
            "The only reasons staff can punish for: /ban, /mute and /kick <player> <reason> accept nothing else,",
            "and the template, not the staff member, decides how long the punishment lasts.",
            "",
            "Each template is keyed by its reason, written exactly as players will see it.",
            "  types      which of BAN, MUTE and KICK may be issued for this reason. May also name a type added by another",
            "             plugin, like VOICE_MUTE: that plugin issues and enforces it, and no command here offers it.",
            "  durations  one entry per offence: the first punishment of a type for this reason lasts as long as the first entry,",
            "             the second as long as the second, and so on; after the last entry it keeps repeating.",
            "             Written like 30d, 12h or 1d12h (d, h, m, s), or permanent. Kicks have no duration,",
            "             and neither do types of other plugins that happen only once.",
            "",
            "Offences are counted per player, reason and type, so an earlier kick never raises a ban.",
            "Punishments that were lifted do not count; expired ones do."
    })
    private Map<String, Template> templates = new LinkedHashMap<>();

    {
        templates.put("Cheating", new Template(List.of("BAN"), List.of("30d", "90d", "permanent")));
        templates.put("Bug abuse", new Template(List.of("BAN", "KICK"), List.of("7d", "30d", "permanent")));
        templates.put("Spam", new Template(List.of("MUTE", "KICK"), List.of("1h", "1d", "7d")));
        templates.put("Insults", new Template(List.of("MUTE"), List.of("1d", "7d", "30d", "permanent")));
    }

    @Getter
    @Configuration
    @NoArgsConstructor
    @AllArgsConstructor
    @SuppressWarnings("FieldMayBeFinal")
    public static class Template {

        // Strings because configlib would write a PunishmentType as a {name: BAN} map.
        private List<String> types = List.of();
        private List<String> durations = List.of();

        /**
         * @param offences how many earlier punishments of this type the player got for this reason
         * @return how long the next one lasts, or null if it is permanent
         */
        public @Nullable Duration duration(final int offences) {
            String duration = durations.get(Math.min(offences, durations.size() - 1));
            return duration.equalsIgnoreCase("permanent") ? null : TimeUtil.parse(duration);
        }
    }

    // The canonical spelling is what gets stored, so offences are counted no matter how staff capitalised it.
    public Optional<String> find(final PunishmentType type, final String reason) {
        return templates.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(reason.strip()) && entry.getValue().types.contains(type.name()))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public List<String> reasons(final PunishmentType type) {
        return templates.entrySet().stream()
                .filter(entry -> entry.getValue().types.contains(type.name()))
                .map(Map.Entry::getKey)
                .toList();
    }

    // Fails the plugin at enable instead of the first /ban that reaches a broken entry.
    @PostProcess
    private void validate() {
        templates.forEach((reason, template) -> {
            if (template.types.isEmpty()) {
                throw new IllegalArgumentException("templates.yml: " + reason + " has no types");
            }
            for (String type : template.types) {
                try {
                    new PunishmentType(type);
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("templates.yml: " + reason + ": " + exception.getMessage());
                }
            }
            if (template.durations.isEmpty() && (template.types.contains("BAN") || template.types.contains("MUTE"))) {
                throw new IllegalArgumentException("templates.yml: " + reason + " has no durations, BAN and MUTE need at least one");
            }
            for (String duration : template.durations) {
                if (duration.equalsIgnoreCase("permanent")) continue;
                try {
                    TimeUtil.parse(duration);
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("templates.yml: " + reason + ": " + exception.getMessage());
                }
            }
        });
    }
}
