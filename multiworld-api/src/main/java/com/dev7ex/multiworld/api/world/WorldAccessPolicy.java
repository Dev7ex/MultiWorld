package com.dev7ex.multiworld.api.world;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A snapshot of per-world entry restrictions. A blacklist takes precedence over a whitelist. */
public record WorldAccessPolicy(boolean whitelistEnabled, boolean blacklistEnabled,
                                Set<UUID> whitelist, Set<UUID> blacklist) {

    public static final WorldAccessPolicy OPEN = new WorldAccessPolicy(false, false, Set.of(), Set.of());

    public WorldAccessPolicy {
        whitelist = Set.copyOf(whitelist);
        blacklist = Set.copyOf(blacklist);
    }

    public boolean permits(final UUID uniqueId) {
        return (!this.blacklistEnabled || !this.blacklist.contains(uniqueId))
                && (!this.whitelistEnabled || this.whitelist.contains(uniqueId));
    }

    public boolean enabled(final boolean white) {
        return white ? this.whitelistEnabled : this.blacklistEnabled;
    }

    public Set<UUID> members(final boolean white) {
        return white ? this.whitelist : this.blacklist;
    }

    public WorldAccessPolicy withEnabled(final boolean white, final boolean enabled) {
        return new WorldAccessPolicy(white ? enabled : this.whitelistEnabled,
                white ? this.blacklistEnabled : enabled, this.whitelist, this.blacklist);
    }

    public WorldAccessPolicy withMember(final boolean white, final UUID uniqueId, final boolean add) {
        final Set<UUID> members = new HashSet<>(this.members(white));
        if (add) members.add(uniqueId); else members.remove(uniqueId);
        return new WorldAccessPolicy(this.whitelistEnabled, this.blacklistEnabled,
                white ? members : this.whitelist, white ? this.blacklist : members);
    }

    public String encode() {
        return (this.whitelistEnabled ? "1" : "0") + "|" + (this.blacklistEnabled ? "1" : "0")
                + "|" + encodeMembers(this.whitelist) + "|" + encodeMembers(this.blacklist);
    }

    public static WorldAccessPolicy decode(final String value) {
        if (value == null || value.isBlank()) return OPEN;
        final String[] fields = value.split("\\|", -1);
        if (fields.length != 4 || !(fields[0].equals("0") || fields[0].equals("1"))
                || !(fields[1].equals("0") || fields[1].equals("1"))) {
            throw new IllegalArgumentException("Invalid world access policy");
        }
        return new WorldAccessPolicy(fields[0].equals("1"), fields[1].equals("1"), decodeMembers(fields[2]), decodeMembers(fields[3]));
    }

    private static String encodeMembers(final Set<UUID> members) {
        return members.stream().map(UUID::toString).sorted().collect(Collectors.joining(","));
    }

    private static Set<UUID> decodeMembers(final String value) {
        if (value.isBlank()) return Set.of();
        final Set<UUID> result = new HashSet<>();
        for (final String uuid : value.split(",", -1)) {
            final UUID id = UUID.fromString(uuid);
            if (!id.toString().equalsIgnoreCase(uuid)) {
                throw new IllegalArgumentException("Invalid member UUID");
            }
            result.add(id);
        }
        return result;
    }
}
