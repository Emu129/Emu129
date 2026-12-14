package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Un groupe de monstres dans GM : cellule;orientation;bonus;id;monstres;-3;apparences;niveaux; puis, pour
 * chaque monstre, « couleurs;accessoires; ». Les listes sont séparées par des virgules, dans le même ordre.
 *
 * @param bonus étoiles de bonus d'expérience affichées sur le groupe, en pour cent
 */
public record MonsterGroupView(int cellId, int orientation, int bonus, int id, List<Member> members)
        implements ActorView {

    private static final int MONSTER_GROUP_TYPE = -3;
    private static final String NO_ACCESSORIES = "0,0,0,0";

    public MonsterGroupView {
        members = List.copyOf(members);
    }

    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(';').append(bonus).append(';').append(id)
                .append(';').append(join(member -> String.valueOf(member.monsterId())))
                .append(';').append(MONSTER_GROUP_TYPE)
                .append(';').append(join(member -> member.gfxId() + "^" + member.scale()))
                .append(';').append(join(member -> String.valueOf(member.level())))
                .append(';');
        for (Member member : members) {
            entry.append(member.colors()).append(';').append(NO_ACCESSORIES).append(';');
        }
    }

    private String join(Function<Member, String> field) {
        return members.stream().map(field).collect(Collectors.joining(","));
    }

    /** @param colors trois couleurs hexadécimales séparées par des virgules, -1 pour celle du dessin */
    public record Member(int monsterId, int gfxId, int scale, int level, String colors) {

        public Member {
            Objects.requireNonNull(colors, "colors");
        }
    }
}
