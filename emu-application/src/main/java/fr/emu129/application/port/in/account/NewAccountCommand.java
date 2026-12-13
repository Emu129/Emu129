package fr.emu129.application.port.in.account;

public record NewAccountCommand(
        String username,
        String plainPassword,
        String nickname,
        String secretQuestion,
        String secretAnswer,
        int gameMasterLevel) {

    @Override
    public String toString() {
        return "NewAccountCommand[username=" + username + ", password=***]";
    }
}
