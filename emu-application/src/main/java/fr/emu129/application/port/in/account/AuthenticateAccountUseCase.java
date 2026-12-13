package fr.emu129.application.port.in.account;

public interface AuthenticateAccountUseCase {

    AuthenticationResult authenticate(String username, String plainPassword);
}
