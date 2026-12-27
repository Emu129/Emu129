package fr.emu129.domain.guild;

/**
 * Le partage de l'expérience d'un combat entre un membre et sa guilde. Le membre perd toute la part promise ; la guilde
 * en reçoit le dixième, et encore moins quand son niveau est loin de celui du membre.
 *
 * @param kept    ce que garde le membre
 * @param toGuild ce que reçoit la guilde
 */
public record GuildExperienceShare(long kept, long toGuild) {

    private static final double PERCENT = 100;
    private static final double GUILD_RATE = 0.10;
    private static final int HUGE_GAP = 70;
    private static final int LARGE_GAP = 31;
    private static final int SMALL_GAP = 10;
    private static final double HUGE_GAP_RATE = 0.10;
    private static final double LARGE_GAP_LOSS = 0.10;
    private static final double SMALL_GAP_LOSS = 0.20;
    private static final int GAP_STEP = 10;
    private static final int LARGE_GAP_SHIFT = 30;

    public static GuildExperienceShare of(long won, int percent, int memberLevel, int guildLevel) {
        long promised = (long) (won * (percent / PERCENT));
        return new GuildExperienceShare(won - promised,
                Math.round(promised * GUILD_RATE * rate(Math.abs(memberLevel - guildLevel))));
    }

    private static double rate(int gap) {
        if (gap >= HUGE_GAP) {
            return HUGE_GAP_RATE;
        }
        if (gap >= LARGE_GAP) {
            return 1 - LARGE_GAP_LOSS * ((gap + LARGE_GAP_SHIFT) / GAP_STEP);
        }
        return gap >= SMALL_GAP ? 1 - SMALL_GAP_LOSS * (gap / GAP_STEP) : 1;
    }
}
