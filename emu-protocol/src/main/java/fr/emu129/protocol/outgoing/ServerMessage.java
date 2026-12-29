package fr.emu129.protocol.outgoing;

/** Un message envoyé au client. {@link #encode()} donne le texte exact, sans le \0 final. */
public sealed interface ServerMessage
        permits LoginResponse, GameResponse, CharacterResponse, MapResponse, SocialResponse, ChatResponse,
                DialogResponse, ItemResponse, QuestResponse, JobResponse, JointCraftResponse, ExchangeResponse,
                AuctionResponse, MerchantResponse, FightResponse, FightFlagResponse, PartyResponse, GuildResponse,
                ConquestResponse, HuntResponse, MountResponse, HouseResponse, ExtensionResponse {

    String encode();
}
