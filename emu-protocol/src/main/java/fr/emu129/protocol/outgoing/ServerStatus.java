package fr.emu129.protocol.outgoing;

/** Une ligne de la liste des serveurs (AH). */
public record ServerStatus(int serverId, State state, int completion, boolean selectable) {

    public enum State {
        OFFLINE(0),
        ONLINE(1),
        SAVING(2);

        private final int code;

        State(int code) {
            this.code = code;
        }

        public int code() {
            return code;
        }
    }

    String encode() {
        return serverId + ";" + state.code() + ";" + completion + ";" + (selectable ? 1 : 0);
    }
}
