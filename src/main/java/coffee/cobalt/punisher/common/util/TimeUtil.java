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
package coffee.cobalt.punisher.common.util;

import lombok.experimental.UtilityClass;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@UtilityClass
public class TimeUtil {

    private static final Pattern DURATION = Pattern.compile("(\\d+[dhms])+");
    private static final Pattern DURATION_PART = Pattern.compile("(\\d+)([dhms])");

    public String format(final Duration duration) {
        long seconds = Math.max(duration.toSeconds(), 0);
        List<String> parts = new ArrayList<>();

        if (seconds / 86_400 > 0) parts.add(seconds / 86_400 + "d");
        if (seconds % 86_400 / 3_600 > 0) parts.add(seconds % 86_400 / 3_600 + "h");
        if (seconds % 3_600 / 60 > 0) parts.add(seconds % 3_600 / 60 + "m");
        if (seconds % 60 > 0 || parts.isEmpty()) parts.add(seconds % 60 + "s");

        return String.join(" ", parts.subList(0, Math.min(2, parts.size())));
    }

    // Reads what format writes, and Cloud's DurationParser format: 1d12h, 30m, 6d 23h.
    public Duration parse(final String input) {
        String compact = input.replace(" ", "").toLowerCase(Locale.ROOT);
        if (!DURATION.matcher(compact).matches()) {
            throw new IllegalArgumentException("'" + input + "' is not a duration like 30d, 12h or 1d12h");
        }

        long seconds = 0;
        Matcher matcher = DURATION_PART.matcher(compact);
        while (matcher.find()) {
            long multiplier = switch (matcher.group(2)) {
                case "d" -> 86_400;
                case "h" -> 3_600;
                case "m" -> 60;
                default -> 1;
            };
            seconds = Math.addExact(seconds, Math.multiplyExact(Long.parseLong(matcher.group(1)), multiplier));
        }
        return Duration.ofSeconds(seconds);
    }
}
