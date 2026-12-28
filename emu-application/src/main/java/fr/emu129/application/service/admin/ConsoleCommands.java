package fr.emu129.application.service.admin;

import java.util.List;

/** Un groupe de commandes sur un même sujet, prêt à être ajouté à la console. */
public interface ConsoleCommands {

    List<ConsoleCommand> commands();
}
