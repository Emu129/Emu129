package fr.emu129.application.service.guild;

import java.util.Objects;

import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.TaxCollector;

/** Un percepteur et ce que lui apporte sa guilde. */
public record TaxCollectorProfile(TaxCollector collector, Guild guild, int level) {

    public TaxCollectorProfile {
        Objects.requireNonNull(collector, "collector");
        Objects.requireNonNull(guild, "guild");
    }

    public int valueOf(GuildCharacteristic characteristic) {
        return guild.boosts().valueOf(characteristic);
    }
}
