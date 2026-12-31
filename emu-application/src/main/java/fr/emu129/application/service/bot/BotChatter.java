package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotRole;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.WeightedChoice;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/**
 * Les bots parlent un peu, avec les phrases réglées par l'administrateur. Seulement si quelqu'un peut les lire, jamais au-delà
 * du nombre de messages par heure, et en privé seulement pour répondre, une fois par joueur.
 */
public final class BotChatter {

    private static final Duration HOUR = Duration.ofHours(1);
    private static final Map<BotTopic, Integer> TOPICS = Map.of(BotTopic.MAP, 6, BotTopic.TRADE, 2, BotTopic.RECRUITMENT, 2);
    /** Un bavard prend la parole plus souvent qu'un autre. */
    private static final int TALKATIVE_WEIGHT = 5;
    /** Personne ne répète ce qui vient d'être dit. */
    private static final int REMEMBERED_PHRASES = 8;

    private final SpeakUseCase speaking;
    private final PresenceRegistry presence;
    private final BotBusiness business;
    private final RandomGenerator random;
    private final Deque<Instant> lastHour = new ArrayDeque<>();
    private final Deque<String> lastPhrases = new ArrayDeque<>();
    private Instant nextAt = Instant.MAX;
    private int rhythm;

    public BotChatter(SpeakUseCase speaking, PresenceRegistry presence, BotBusiness business, RandomGenerator random) {
        this.speaking = Objects.requireNonNull(speaking, "speaking");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.business = Objects.requireNonNull(business, "business");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** L'un d'eux prend peut-être la parole. */
    void chat(Collection<Bot> bots, BotTalk talk, Instant now) {
        if (talk.messagesPerHour() != rhythm) {
            rhythm = talk.messagesPerHour();
            nextAt = rhythm == 0 ? Instant.MAX : now.plus(pause());
        }
        if (now.isBefore(nextAt)) {
            return;
        }
        nextAt = now.plus(pause());
        if (hasRoom(now)) {
            say(bots, talk, now);
        }
    }

    private Duration pause() {
        long average = HOUR.toMillis() / rhythm;
        return Duration.ofMillis(random.nextLong(average / 2, average * 3 / 2 + 1));
    }

    private boolean hasRoom(Instant now) {
        while (!lastHour.isEmpty() && !lastHour.peekFirst().isAfter(now.minus(HOUR))) {
            lastHour.removeFirst();
        }
        return lastHour.size() < rhythm;
    }

    private void say(Collection<Bot> bots, BotTalk talk, Instant now) {
        BotTopic topic = WeightedChoice.among(TOPICS, random).orElseThrow();
        List<OnlinePlayer> readers = presence.all().stream().filter(player -> !player.character().id().isBot()).toList();
        List<Bot> speakers = new ArrayList<>();
        for (Bot bot : bots) {
            Optional<OnlinePlayer> speaker = presence.find(bot.id()).filter(player -> !player.fighting());
            if (speaker.isPresent() && readers.stream().anyMatch(reader -> topic != BotTopic.MAP
                    || reader.mapId() == speaker.get().mapId() && !reader.fighting())) {
                int weight = bot.activity() == BotActivity.CHAT ? TALKATIVE_WEIGHT : 1;
                for (int i = 0; i < weight; i++) {
                    speakers.add(bot);
                }
            }
        }
        if (speakers.isEmpty()) {
            return;
        }
        Bot bot = speakers.get(random.nextInt(speakers.size()));
        phraseFor(bot, talk.phrasesAbout(topic)).ifPresent(text -> {
            speaking.speak(new SpeakCommand(bot.id(), channelOf(topic), text, ""));
            lastHour.addLast(now);
        });
    }

    private static ChatChannel channelOf(BotTopic topic) {
        return switch (topic) {
            case MAP, ESCORT -> ChatChannel.MAP;
            case TRADE -> ChatChannel.TRADE;
            case RECRUITMENT -> ChatChannel.RECRUITMENT;
            case REPLY -> ChatChannel.PRIVATE;
        };
    }

    /** Une phrase que ce bot peut dire sans mentir : il ne parle d'un lot que s'il en a un en vente. */
    private Optional<String> phraseFor(Bot bot, List<String> phrases) {
        List<BotBusiness.Offer> offers = business.offersOf(bot.id());
        List<String> sayable = phrases.stream().filter(phrase -> !lastPhrases.contains(phrase))
                .filter(phrase -> !offers.isEmpty() || !phrase.contains("{item}") && !phrase.contains("{price}")).toList();
        if (sayable.isEmpty()) {
            return Optional.empty();
        }
        String phrase = sayable.get(random.nextInt(sayable.size()));
        lastPhrases.addLast(phrase);
        if (lastPhrases.size() > Math.min(REMEMBERED_PHRASES, phrases.size() / 2)) {
            lastPhrases.removeFirst();
        }
        String text = filled(phrase, bot);
        if (offers.isEmpty()) {
            return Optional.of(text);
        }
        BotBusiness.Offer offer = offers.get(random.nextInt(offers.size()));
        return Optional.of(text.replace("{item}", offer.item()).replace("{price}", String.valueOf(offer.price())));
    }

    private String filled(String phrase, Bot bot) {
        String said = phrase.replace("{zone}", bot.zone().label());
        return presence.find(bot.id()).map(OnlinePlayer::character).map(self -> said
                .replace("{level}", String.valueOf(self.level().value()))
                .replace("{role}", BotRole.of(self.breed()).label())).orElse(said);
    }

    /** Il rejoint un joueur, qui l'attendait : ce mot-là ne compte pas parmi ceux de l'heure. */
    void greet(Bot bot, BotTalk talk) {
        if (talk.messagesPerHour() > 0) {
            phraseFor(bot, talk.phrasesAbout(BotTopic.ESCORT))
                    .ifPresent(text -> speaking.speak(new SpeakCommand(bot.id(), ChatChannel.MAP, text, "")));
        }
    }

    /** Quelqu'un lui a écrit : il répondra une fois, le temps de taper. */
    void hear(Bot bot, CharacterId sender, Instant now) {
        if (rhythm > 0 && bot.meets(sender)) {
            bot.answerLater(new Bot.Answer(now.plusMillis(random.nextLong(3_000, 9_000)), sender));
        }
    }

    void answer(Bot bot, BotTalk talk, Instant now) {
        bot.takeAnswer(now).flatMap(answer -> presence.find(answer.to())).ifPresent(player -> {
            List<String> replies = talk.phrasesAbout(BotTopic.REPLY).stream()
                    .filter(phrase -> !phrase.contains("{item}") && !phrase.contains("{price}")).toList();
            if (talk.messagesPerHour() > 0 && !replies.isEmpty()) {
                speaking.speak(SpeakCommand.whisper(bot.id(), player.character().name().value(),
                        filled(replies.get(random.nextInt(replies.size())), bot), ""));
            }
        });
    }
}
