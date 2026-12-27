package fr.emu129.domain.guild;

/** Un droit d'un membre, avec son bit dans le message gS du client. Le meneur les a tous. */
public enum GuildRight {
    MANAGE_BOOSTS(2),
    MANAGE_RIGHTS(4),
    INVITE(8),
    BANISH(16),
    MANAGE_ALL_EXPERIENCE(32),
    MANAGE_RANKS(64),
    HIRE_TAX_COLLECTOR(128),
    MANAGE_OWN_EXPERIENCE(256),
    COLLECT(512),
    USE_MOUNT_PARKS(4096),
    ARRANGE_MOUNT_PARKS(8192),
    MANAGE_OTHER_MOUNTS(16384),
    DEFENCE_PRIORITY(32768),
    COLLECT_OWN(65536),
    EDIT_NOTE(131072),
    EDIT_INFORMATION(262144);

    private final int bit;

    GuildRight(int bit) {
        this.bit = bit;
    }

    public int bit() {
        return bit;
    }
}
