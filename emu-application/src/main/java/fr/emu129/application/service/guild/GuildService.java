package fr.emu129.application.service.guild;

import java.time.Clock;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildExperienceShare;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.guild.GuildText;
import fr.emu129.domain.world.MapLayout;

/**
 * Les guildes, gardées dans la sauvegarde. Les invitations et les créations en cours restent en mémoire : une invitation
 * à la fois par joueur, qu'il invite ou qu'il soit invité.
 */
public final class GuildService implements GuildUseCase, GuildExperience {

    /** La salle du temple des guildes, et l'objet devant lequel on en crée une. */
    static final int CREATION_MAP = 2196;
    static final int CREATION_OBJECT = 1324;

    private final PresenceRegistry presence;
    private final GuildRepository guilds;
    private final CharacterRepository characters;
    private final Inventories inventories;
    private final MapRepository maps;
    private final ExperienceRepository experience;
    private final UnitOfWork unitOfWork;
    private final Clock clock;
    private final int minMembers;
    private final GuildRoster roster;
    /** Ceux qui ont la fenêtre de création ouverte, et s'ils doivent donner l'objet de création. */
    private final Map<CharacterId, Boolean> founders = new HashMap<>();
    /** Prévenus juste avant qu'une guilde disparaisse. */
    private final List<Consumer<Guild>> disbandListeners = new CopyOnWriteArrayList<>();
    /** Prévenus quand un membre a quitté une guilde qui continue sans lui. */
    private final List<BiConsumer<GuildId, CharacterId>> departureListeners = new CopyOnWriteArrayList<>();
    /** Invité → celui qui l'invite. */
    private final Map<CharacterId, CharacterId> invitations = new HashMap<>();

    /** Avec le nombre minimum de membres de la 1.29. */
    public GuildService(PresenceRegistry presence, GuildRepository guilds, CharacterRepository characters,
                        Inventories inventories, MapRepository maps, ExperienceRepository experience,
                        ToIntFunction<CharacterId> achievementScores, UnitOfWork unitOfWork, Clock clock) {
        this(presence, guilds, characters, inventories, maps, experience, achievementScores, unitOfWork, clock,
                Guild.DEFAULT_MIN_MEMBERS);
    }

    /**
     * @param achievementScores points de succès d'un personnage, montrés sur sa fiche de membre
     * @param minMembers        membres qu'il faut à une guilde pour être affichée en entier et avoir des percepteurs
     */
    public GuildService(PresenceRegistry presence, GuildRepository guilds, CharacterRepository characters,
                        Inventories inventories, MapRepository maps, ExperienceRepository experience,
                        ToIntFunction<CharacterId> achievementScores, UnitOfWork unitOfWork, Clock clock,
                        int minMembers) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.minMembers = minMembers;
        this.roster = new GuildRoster(presence, characters, inventories, achievementScores, clock);
    }

    /** Membres qu'il faut à une guilde sur ce serveur. */
    public int minMembers() {
        return minMembers;
    }

    boolean isValid(Guild guild, int members) {
        return guild.isValidWith(members, minMembers);
    }

    /** Appelle listener juste avant qu'une guilde disparaisse, avec son dernier membre ou dissoute. */
    public void onDisbanded(Consumer<Guild> listener) {
        disbandListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Appelle listener quand un membre a quitté sa guilde, de lui-même ou non ; pas quand elle disparaît. */
    public void onDeparture(BiConsumer<GuildId, CharacterId> listener) {
        departureListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    // ------------------------------------------------------------------ création

    @Override
    public synchronized boolean openCreation(CharacterId characterId, int cellId) {
        Optional<OnlinePlayer> founder = presence.find(characterId).filter(player -> !player.fighting())
                .filter(player -> player.mapId() == CREATION_MAP && isInFrontOfCreationObject(player, cellId));
        if (founder.isEmpty()) {
            return false;
        }
        if (founder.get().guild().isPresent()) {
            roster.tell(characterId, new GuildEvent.AlreadyInGuild());
        } else if (!hasCreationItem(characterId)) {
            roster.tell(characterId, new GuildEvent.CreationItemMissing());
        } else {
            founders.put(characterId, true);
            roster.tell(characterId, new GuildEvent.CreationOpened());
        }
        return true;
    }

    private boolean isInFrontOfCreationObject(OnlinePlayer player, int cellId) {
        return maps.findById(player.mapId()).map(MapLayout::of)
                .filter(layout -> layout.cell(cellId)
                        .filter(cell -> cell.interactiveObject() == CREATION_OBJECT).isPresent())
                .filter(layout -> layout.areClose(player.cellId(), cellId)).isPresent();
    }

    private boolean hasCreationItem(CharacterId characterId) {
        return inventories.of(characterId).items().stream()
                .anyMatch(item -> !item.isEquipped() && item.template().id() == Guild.CREATION_ITEM);
    }

    /**
     * Un maître du jeu ouvre la fenêtre de création à ce joueur, sans l'objet nécessaire.
     *
     * @return faux s'il n'est pas en jeu ou s'il a déjà une guilde
     */
    public synchronized boolean openCreationFreely(CharacterId characterId) {
        if (presence.find(characterId).filter(player -> player.guild().isEmpty()).isEmpty()) {
            return false;
        }
        founders.put(characterId, false);
        roster.tell(characterId, new GuildEvent.CreationOpened());
        return true;
    }

    @Override
    public synchronized Creation create(CharacterId characterId, GuildRequestedLook look) {
        Boolean givesItem = founders.get(characterId);
        if (givesItem == null || presence.find(characterId).isEmpty()) {
            return Creation.NOT_CREATING;
        }
        if (guilds.guildOf(characterId).isPresent()) {
            return Creation.ALREADY_IN_GUILD;
        }
        guilds.removeEmpty();
        Optional<GuildName> name = GuildName.parse(look.name())
                .filter(wanted -> guilds.findByName(wanted.value()).isEmpty());
        if (name.isEmpty()) {
            return Creation.NAME_REFUSED;
        }
        Optional<GuildEmblem> emblem = GuildEmblem
                .parse(look.background(), look.backgroundColor(), look.symbol(), look.symbolColor())
                .filter(wanted -> !guilds.isEmblemUsed(wanted));
        if (emblem.isEmpty()) {
            return Creation.EMBLEM_REFUSED;
        }
        if (givesItem && !hasCreationItem(characterId)) {
            return Creation.ITEM_MISSING;
        }
        unitOfWork.run(() -> {
            Guild guild = guilds.add(name.get(), emblem.get());
            guilds.addMember(guild.id(), GuildMember.leader(characterId));
        });
        founders.remove(characterId);
        if (givesItem) {
            inventories.take(characterId, Guild.CREATION_ITEM, 1);
        }
        GuildIdentity guild = identityOf(characterId).orElseThrow();
        roster.show(characterId, Optional.of(guild));
        roster.tell(characterId, new GuildEvent.MembershipShown(guild, GuildRights.LEADER));
        return Creation.CREATED;
    }

    @Override
    public synchronized void cancelCreation(CharacterId characterId) {
        founders.remove(characterId);
    }

    // ------------------------------------------------------------------ consulter

    /** Le nom et le blason de sa guilde ; vide s'il n'en a pas. */
    public synchronized Optional<GuildIdentity> identityOf(CharacterId characterId) {
        return guilds.guildOf(characterId).flatMap(guilds::find).map(Guild::identity);
    }

    @Override
    public synchronized Optional<GuildSheet> guildOf(CharacterId characterId) {
        return load(characterId).map(this::sheet);
    }

    private GuildSheet sheet(Membership found) {
        GuildLevels levels = levels();
        int level = levels.levelFor(found.guild().experience());
        return new GuildSheet(found.guild(), found.member(), isValid(found.guild(), found.members().size()), level,
                levels.floorOf(level), levels.ceilingOf(level));
    }

    @Override
    public synchronized List<GuildMemberSheet> membersFor(CharacterId characterId) {
        return load(characterId).stream().flatMap(found -> found.members().stream())
                .flatMap(member -> roster.sheetOf(member).stream()).toList();
    }

    /** Pour {@link GuildAdministration}, qui prévient les mêmes joueurs. */
    GuildRoster roster() {
        return roster;
    }

    GuildLevels levels() {
        return new GuildLevels(experience.load());
    }

    /** Un joueur dans sa guilde, avec tous les membres. */
    private record Membership(Guild guild, List<GuildMember> members, GuildMember member) {

        GuildId id() {
            return guild.id();
        }

        Optional<GuildMember> find(CharacterId id) {
            return members.stream().filter(other -> other.id().equals(id)).findFirst();
        }
    }

    private Optional<Membership> load(CharacterId characterId) {
        return guilds.guildOf(characterId).flatMap(guilds::find).map(guild -> {
            List<GuildMember> members = ledMembers(guild);
            return new Membership(guild, members, members.stream()
                    .filter(member -> member.id().equals(characterId)).findFirst().orElseThrow());
        });
    }

    /** Une guilde dont le personnage meneur a été supprimé passe à un autre membre : le plus proche de lui. */
    private List<GuildMember> ledMembers(Guild guild) {
        List<GuildMember> members = guilds.members(guild.id());
        if (members.stream().anyMatch(GuildMember::isLeader)) {
            return members;
        }
        GuildMember leader = members.stream()
                .max(Comparator.comparing((GuildMember member) -> member.rank() == GuildMember.SECOND_RANK)
                        .thenComparingLong(GuildMember::experienceGiven)
                        .thenComparing(member -> -member.id().value()))
                .orElseThrow().promoted();
        guilds.updateMember(leader);
        roster.tell(leader.id(), new GuildEvent.MembershipShown(guild.identity(), leader.rights()));
        roster.tellGuild(guild.id(), new GuildEvent.LeaderReplaced(roster.nameOf(leader.id()), guild.name().value()));
        return guilds.members(guild.id());
    }

    // ------------------------------------------------------------------ inviter

    @Override
    public synchronized Invitation invite(CharacterId inviterId, String invitedName) {
        Optional<Membership> inviter = load(inviterId);
        if (inviter.isEmpty() || !inviter.get().member().can(GuildRight.INVITE)) {
            return Invitation.NOT_ALLOWED;
        }
        Optional<OnlinePlayer> invited = presence.findByName(invitedName);
        if (invited.isEmpty()) {
            return Invitation.NOT_FOUND;
        }
        CharacterId invitedId = invited.get().character().id();
        if (invited.get().guild().isPresent()) {
            return Invitation.ALREADY_IN_GUILD;
        }
        if (invited.get().fighting() || isBusy(invitedId) || isBusy(inviterId)) {
            return Invitation.BUSY;
        }
        if (isFull(inviter.get())) {
            return Invitation.FULL;
        }
        invitations.put(invitedId, inviterId);
        roster.tell(inviterId, new GuildEvent.InvitationSent(invited.get().character().name().value()));
        roster.tell(invitedId, new GuildEvent.InvitationReceived(inviterId.value(), roster.nameOf(inviterId),
                inviter.get().guild().name().value()));
        return Invitation.SENT;
    }

    private boolean isBusy(CharacterId id) {
        return founders.containsKey(id) || invitations.containsKey(id) || invitations.containsValue(id);
    }

    private boolean isFull(Membership found) {
        return found.members().size() >= Guild.maxMembersAt(levels().levelFor(found.guild().experience()));
    }

    @Override
    public synchronized void acceptInvitation(CharacterId invitedId) {
        CharacterId inviterId = invitations.remove(invitedId);
        if (inviterId == null) {
            return;
        }
        roster.tell(invitedId, new GuildEvent.InvitationClosed());
        Optional<Membership> inviter = load(inviterId)
                .filter(found -> found.member().can(GuildRight.INVITE) && !isFull(found));
        if (inviter.isEmpty() || presence.find(invitedId).isEmpty() || guilds.guildOf(invitedId).isPresent()) {
            roster.tell(inviterId, new GuildEvent.InvitationClosed());
            return;
        }
        roster.tell(inviterId, new GuildEvent.InvitationAccepted(roster.nameOf(invitedId)));
        welcome(inviter.get().guild(), invitedId);
    }

    /** Il entre dans la guilde, à l'essai ; l'appelant a vérifié qu'il n'en a pas et qu'il reste de la place. */
    synchronized void welcome(Guild guild, CharacterId characterId) {
        GuildMember newcomer = GuildMember.newcomer(characterId);
        guilds.addMember(guild.id(), newcomer);
        roster.show(characterId, Optional.of(guild.identity()));
        roster.tell(characterId, new GuildEvent.MembershipShown(guild.identity(), newcomer.rights()));
        roster.tell(characterId, new GuildEvent.RanksRenamed(guild.rankNames()));
        roster.tell(characterId, new GuildEvent.Welcomed());
        tellMember(guild.id(), newcomer);
    }

    @Override
    public synchronized void refuseInvitation(CharacterId characterId) {
        CharacterId inviterId = invitations.remove(characterId);
        if (inviterId != null) {
            roster.tell(inviterId, new GuildEvent.InvitationRefused(roster.nameOf(characterId)));
            roster.tell(characterId, new GuildEvent.InvitationClosed());
            return;
        }
        invitations.entrySet().stream().filter(entry -> entry.getValue().equals(characterId))
                .map(Map.Entry::getKey).findFirst().ifPresent(invitedId -> {
                    invitations.remove(invitedId);
                    roster.tell(invitedId, new GuildEvent.InvitationClosed());
                    roster.tell(characterId, new GuildEvent.InvitationClosed());
                });
    }

    @Override
    public synchronized void leaveGame(CharacterId characterId) {
        cancelCreation(characterId);
        refuseInvitation(characterId);
    }

    // ------------------------------------------------------------------ membres

    @Override
    public synchronized Departure dismiss(CharacterId authorId, String memberName) {
        Optional<Membership> author = load(authorId);
        Optional<GuildMember> target = author.flatMap(found -> characters.findByName(memberName)
                .flatMap(character -> found.find(character.id())));
        String authorName = roster.nameOf(authorId);
        if (target.isEmpty()) {
            return new Departure(Departure.Outcome.NOT_A_MEMBER, authorName, memberName);
        }
        CharacterId leaving = target.get().id();
        String leavingName = roster.nameOf(leaving);
        Departure.Outcome outcome = departure(author.get(), target.get());
        if (outcome == Departure.Outcome.DONE) {
            remove(author.get(), leaving);
            if (!leaving.equals(authorId)) {
                roster.tell(leaving, new GuildEvent.Banished(authorName));
            }
        }
        return new Departure(outcome, authorName, leavingName);
    }

    private static Departure.Outcome departure(Membership author, GuildMember target) {
        if (target.equals(author.member())) {
            return target.isLeader() && author.members().size() > 1 ? Departure.Outcome.LEADER_STAYS
                    : Departure.Outcome.DONE;
        }
        return target.isLeader() || !author.member().can(GuildRight.BANISH) ? Departure.Outcome.NOT_ALLOWED
                : Departure.Outcome.DONE;
    }

    private void remove(Membership found, CharacterId leaving) {
        if (found.members().size() == 1) {
            end(found.id());
        } else {
            withdraw(found.id(), leaving);
        }
        roster.show(leaving, Optional.empty());
        roster.tellGuild(found.id(), new GuildEvent.MemberGone(leaving.value()));
    }

    /** Ce membre quitte la guilde, qui continue sans lui. */
    synchronized void withdraw(GuildId id, CharacterId leaving) {
        guilds.removeMember(leaving);
        departureListeners.forEach(listener -> listener.accept(id, leaving));
    }

    /** La guilde disparaît, avec tout ce qui est à elle. */
    synchronized void end(GuildId id) {
        guilds.find(id).ifPresent(guild -> disbandListeners.forEach(listener -> listener.accept(guild)));
        guilds.remove(id);
    }

    @Override
    public synchronized void changeMember(CharacterId authorId, CharacterId memberId, int rank,
                                          int experiencePercent, GuildRights rights) {
        Optional<Membership> author = load(authorId);
        Optional<GuildMember> target = author.flatMap(found -> found.find(memberId));
        if (target.isEmpty()) {
            return;
        }
        GuildMember before = target.get();
        GuildMember changing = author.get().member();
        if (changing.isLeader() && !before.isLeader() && rank == GuildMember.LEADER_RANK) {
            crown(memberId);
            return;
        }
        GuildMember after = before.changedBy(changing, rank, experiencePercent, rights);
        if (!after.equals(before)) {
            guilds.updateMember(after);
        }
        // Même refusée, la demande a déjà changé la fenêtre de son auteur : elle reprend les vraies valeurs.
        tellChange(author.get().guild(), after);
    }

    /** Il prend la tête de sa guilde ; l'ancien meneur devient bras droit. */
    synchronized void crown(CharacterId characterId) {
        load(characterId).filter(found -> !found.member().isLeader()).ifPresent(found -> {
            GuildMember former = found.members().stream().filter(GuildMember::isLeader).findFirst().orElseThrow()
                    .steppedDown();
            GuildMember leader = found.member().promoted();
            unitOfWork.run(() -> {
                guilds.updateMember(former);
                guilds.updateMember(leader);
            });
            tellChange(found.guild(), former);
            tellChange(found.guild(), leader);
        });
    }

    void tellChange(Guild guild, GuildMember member) {
        roster.tell(member.id(), new GuildEvent.MembershipShown(guild.identity(), member.rights()));
        tellMember(guild.id(), member);
    }

    private void tellMember(GuildId guildId, GuildMember member) {
        roster.sheetOf(member).ifPresent(sheet -> roster.tellGuild(guildId, new GuildEvent.MemberChanged(sheet)));
    }

    // ------------------------------------------------------------------ textes et rangs

    @Override
    public synchronized boolean writeNote(CharacterId authorId, String text) {
        return change(authorId, GuildRight.EDIT_NOTE, guild -> guild.withNote(GuildText.written(text,
                GuildText.MAX_NOTE_LENGTH, roster.nameOf(authorId), clock.instant())));
    }

    @Override
    public synchronized boolean writeInformation(CharacterId authorId, String text) {
        return change(authorId, GuildRight.EDIT_INFORMATION, guild -> guild.withInformation(GuildText.written(text,
                GuildText.MAX_INFORMATION_LENGTH, roster.nameOf(authorId), clock.instant())));
    }

    private boolean change(CharacterId authorId, GuildRight right, UnaryOperator<Guild> change) {
        Optional<Membership> author = load(authorId).filter(found -> found.member().can(right));
        author.ifPresent(found -> guilds.update(change.apply(found.guild())));
        return author.isPresent();
    }

    @Override
    public synchronized void renameRanks(CharacterId authorId, Map<Integer, String> names) {
        Map<Integer, String> accepted = names.entrySet().stream()
                .filter(entry -> entry.getKey() >= GuildMember.TRIAL_RANK && entry.getKey() <= GuildMember.MAX_RANK)
                .filter(entry -> entry.getValue().isEmpty() || Guild.isRankName(entry.getValue()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        load(authorId).filter(found -> found.member().isLeader() && !accepted.isEmpty()).ifPresent(found -> {
            guilds.update(found.guild().withRankNames(accepted));
            roster.tellGuild(found.id(), new GuildEvent.RanksRenamed(accepted));
        });
    }

    @Override
    public synchronized void resetRankNames(CharacterId authorId) {
        load(authorId).ifPresent(found -> renameRanks(authorId, found.guild().rankNames().keySet().stream()
                .collect(Collectors.toMap(rank -> rank, rank -> ""))));
    }

    // ------------------------------------------------------------------ améliorations

    @Override
    public synchronized boolean improve(CharacterId authorId, GuildCharacteristic characteristic) {
        return improver(authorId).flatMap(sheet -> sheet.guild().boosts()
                .improve(characteristic, sheet.boostPoints()).map(sheet.guild()::withBoosts))
                .map(this::update).isPresent();
    }

    @Override
    public synchronized boolean improveSpell(CharacterId authorId, int spellId) {
        return improver(authorId).flatMap(sheet -> sheet.guild().boosts()
                .improveSpell(spellId, sheet.boostPoints()).map(sheet.guild()::withBoosts))
                .map(this::update).isPresent();
    }

    private Optional<GuildSheet> improver(CharacterId authorId) {
        return guildOf(authorId).filter(GuildSheet::valid)
                .filter(sheet -> sheet.member().can(GuildRight.MANAGE_BOOSTS));
    }

    private Guild update(Guild guild) {
        guilds.update(guild);
        return guild;
    }

    // ------------------------------------------------------------------ expérience

    @Override
    public synchronized GuildExperienceShare share(CharacterId characterId, int level, long won) {
        Optional<Membership> found = load(characterId).filter(guild -> guild.member().experiencePercent() > 0);
        if (won <= 0 || found.isEmpty()) {
            return new GuildExperienceShare(won, 0);
        }
        Guild guild = found.get().guild();
        GuildMember member = found.get().member();
        GuildExperienceShare share = GuildExperienceShare.of(won, member.experiencePercent(), level,
                levels().levelFor(guild.experience()));
        if (share.toGuild() > 0) {
            unitOfWork.run(() -> {
                guilds.update(guild.withExperience(guild.experience() + share.toGuild()));
                guilds.updateMember(new GuildMember(member.id(), member.rank(), member.rights(),
                        member.experiencePercent(), member.experienceGiven() + share.toGuild()));
            });
        }
        return share;
    }

    /** Ce que rapportent ses percepteurs. */
    public synchronized void gainExperience(GuildId id, long gained) {
        if (gained > 0) {
            guilds.find(id).ifPresent(guild -> guilds.update(guild.withExperience(guild.experience() + gained)));
        }
    }

    // ------------------------------------------------------------------ maîtres du jeu

    /** Porte la guilde au début de ce niveau ; vide si ce personnage n'a pas de guilde. */
    public synchronized Optional<GuildSheet> setLevel(CharacterId characterId, int level) {
        return load(characterId).map(found -> {
            guilds.update(found.guild().withExperience(levels().floorOf(level)));
            return guildOf(characterId).orElseThrow();
        });
    }

    /** Dispense la guilde du nombre minimal de membres, ou non ; vide si ce personnage n'a pas de guilde. */
    public synchronized Optional<GuildSheet> waiveSize(CharacterId characterId, boolean waived) {
        return load(characterId).map(found -> {
            guilds.update(found.guild().withSizeWaived(waived));
            return guildOf(characterId).orElseThrow();
        });
    }
}
