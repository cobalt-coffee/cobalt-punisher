package coffee.cobalt.punisher.common.util;

import lombok.experimental.UtilityClass;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class TimeUtil {

    public String format(Duration duration) {
        long seconds = Math.max(duration.toSeconds(), 0);
        List<String> parts = new ArrayList<>();

        if (seconds / 86_400 > 0) parts.add(seconds / 86_400 + "d");
        if (seconds % 86_400 / 3_600 > 0) parts.add(seconds % 86_400 / 3_600 + "h");
        if (seconds % 3_600 / 60 > 0) parts.add(seconds % 3_600 / 60 + "m");
        if (seconds % 60 > 0 || parts.isEmpty()) parts.add(seconds % 60 + "s");

        return String.join(" ", parts.subList(0, Math.min(2, parts.size())));
    }
}
