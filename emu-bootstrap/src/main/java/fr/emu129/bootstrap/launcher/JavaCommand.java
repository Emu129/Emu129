package fr.emu129.bootstrap.launcher;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.config.ServerRole;

/** Relance ce même jar avec un autre rôle. */
final class JavaCommand {

    /** Options Java du serveur de jeu et de la mise à jour des bases, comme quand il n'y avait qu'un processus. */
    private static final String JAVA_OPTIONS = "JAVA_OPTS";
    /** Options Java du serveur de connexion, bien plus petit. */
    private static final String LOGIN_JAVA_OPTIONS = "LOGIN_JAVA_OPTS";

    private final List<String> arguments;
    private final Map<String, String> environment;

    JavaCommand(List<String> arguments, Map<String, String> environment) {
        this.arguments = List.copyOf(arguments);
        this.environment = Map.copyOf(environment);
    }

    /** Réglage demandé au lanceur lui-même : son argument, sinon la variable d'environnement que Spring lirait. */
    String setting(String name, String defaultValue) {
        String prefix = "--" + name + "=";
        return arguments.stream().filter(argument -> argument.startsWith(prefix))
                .map(argument -> argument.substring(prefix.length())).findFirst()
                .orElseGet(() -> environment.getOrDefault(
                        name.replace("-", "").replace('.', '_').toUpperCase(Locale.ROOT), defaultValue));
    }

    /** @param settings réglages propres à ce rôle : ils remplacent ceux de l'environnement et des arguments */
    ProcessBuilder server(ServerRole role, List<String> settings, Map<String, String> secrets) {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("--enable-native-access=ALL-UNNAMED");
        // Les lignes relayées sont relues dans ce même encodage, quelle que soit la langue de la machine.
        command.add("-Dstdout.encoding=" + StandardCharsets.UTF_8);
        command.add("-Dstderr.encoding=" + StandardCharsets.UTF_8);
        command.addAll(javaOptions(role));
        command.addAll(program(System.getProperty("java.class.path")));
        List<String> own = new ArrayList<>(settings);
        own.addFirst("--" + ServerRole.PROPERTY + "=" + role.name().toLowerCase(Locale.ROOT));
        // Spring mettrait bout à bout deux valeurs du même réglage.
        Set<String> ownNames = own.stream().map(JavaCommand::settingName).collect(Collectors.toSet());
        arguments.stream().filter(argument -> !ownNames.contains(settingName(argument))).forEach(command::add);
        command.addAll(own);
        ProcessBuilder process = new ProcessBuilder(command).redirectErrorStream(true);
        process.environment().putAll(secrets);
        if (role == ServerRole.LOGIN) {
            // Deux processus ne peuvent pas faire tourner le même journal des paquets.
            process.environment().put("EMU_PACKETS_LOG", "packets-login");
        }
        return process;
    }

    private List<String> javaOptions(ServerRole role) {
        String options = environment.getOrDefault(role == ServerRole.LOGIN ? LOGIN_JAVA_OPTIONS : JAVA_OPTIONS, "");
        return options.isBlank() ? List.of() : List.of(options.strip().split("\\s+"));
    }

    private static String settingName(String argument) {
        return argument.split("=", 2)[0];
    }

    /** Le jar assemblé porte sa classe principale ; dans l'éditeur ou les tests, il n'y a pas de jar. */
    private static List<String> program(String classPath) {
        return classPath.endsWith("emu129.jar") && !classPath.contains(System.getProperty("path.separator"))
                ? List.of("-jar", classPath)
                : List.of("-cp", classPath, Emu129Application.class.getName());
    }
}
