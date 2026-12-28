package fr.emu129.protocol.outgoing;

/** Un message envoyé au client. {@link #encode()} donne le texte exact, sans le \0 final. */
public sealed interface ServerMessage
        permits LoginResponse, GameResponse, InGameResponse, ChatResponse, MountResponse, AuctionResponse,
                MerchantResponse, JointCraftResponse, GuildResponse, HouseResponse, ConquestResponse,
                HuntResponse {

    String encode();
}
