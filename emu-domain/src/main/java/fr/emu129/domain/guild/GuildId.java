package fr.emu129.domain.guild;

public record GuildId(long value) {

    public GuildId {
        if (value <= 0) {
            throw new IllegalArgumentException("Guild id must be positive: " + value);
        }
    }
}
