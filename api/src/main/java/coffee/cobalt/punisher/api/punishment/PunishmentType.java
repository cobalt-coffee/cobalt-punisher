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
package coffee.cobalt.punisher.api.punishment;

/**
 * The name is what makes two types equal on every server, so compare them with {@code equals},
 * never {@code ==}: a type that came from the database or Redis is a different object from your constant.
 * <p>
 * A plugin adds its own kind of punishment by creating a type with its own name. CobaltPunisher stores,
 * escalates and announces it and lists it in the history, but it only enforces {@link #MUTE}, {@link #BAN}
 * and {@link #KICK}. Enforcing yours is up to your plugin, through the issued and revoked events
 * or by extending {@link CustomPunishment}, which does the bookkeeping for you.
 * <p>
 * {@code templates.yml} is per server, so each server that calls
 * {@link coffee.cobalt.punisher.api.CobaltPunisherApi#punish} needs entries with {@code types: [THE_NAME]}.
 *
 * @param name 1 to 16 characters of {@code A-Z}, {@code 0-9} and {@code _}
 * @param oneShot true if it happens once, like a kick, instead of lasting for some time. A one-shot
 *                punishment has no duration, is never in force, can't be lifted and is only kept for
 *                the history. Two types with the same name are equal even if this differs.
 */
public record PunishmentType(String name, boolean oneShot) {

    /**
     * Blocks regular chat on the backends. Muted players can still run commands.
     */
    public static final PunishmentType MUTE = new PunishmentType("MUTE");

    /**
     * Disconnects the player and refuses their logins while it is in force.
     */
    public static final PunishmentType BAN = new PunishmentType("BAN");

    /**
     * Disconnects the player once. A kick is never in force and is only kept for the history.
     */
    public static final PunishmentType KICK = new PunishmentType("KICK", true);

    public PunishmentType {
        // The bound comes from the type VARCHAR(16) column.
        if (!name.matches("[A-Z0-9_]{1,16}")) {
            throw new IllegalArgumentException("'" + name + "' is not a punishment type, use 1 to 16 characters of A-Z, 0-9 and _");
        }
    }

    /**
     * A type that lasts for some time, unless the name is that of {@link #KICK}.
     */
    public PunishmentType(final String name) {
        this(name, name.equals("KICK"));
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof PunishmentType type && name.equals(type.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
