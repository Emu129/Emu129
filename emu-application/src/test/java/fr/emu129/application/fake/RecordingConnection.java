package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PlayerConnection;

public final class RecordingConnection implements PlayerConnection {

    private final List<GameNotification> received = new ArrayList<>();

    @Override
    public void notify(GameNotification notification) {
        received.add(notification);
    }

    public List<GameNotification> received() {
        return received;
    }
}
