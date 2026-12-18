package fr.emu129.infrastructure.lang;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.infrastructure.lang.script.Expression.BooleanValue;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.Member;
import fr.emu129.infrastructure.lang.script.Expression.MethodCall;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.ScriptReader;
import fr.emu129.infrastructure.lang.script.ScriptWriter;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.Statement.Evaluate;
import fr.emu129.infrastructure.lang.script.Statement.SetVariable;
import fr.emu129.infrastructure.lang.script.SwfScriptReader;
import fr.emu129.infrastructure.lang.script.SwfScriptWriter;

/**
 * Passage entre un fichier lang du client (SWF) et sa source texte versionnée dans lang/text.
 *
 * <p>Tous les fichiers lang commencent par les mêmes lignes (FILE_BEGIN, autorisation du domaine, VERSION)
 * et finissent par FILE_END. Elles ne sont pas dans le texte : la compilation les ajoute, avec la version
 * annoncée au client, pour que le fichier et versions_&lt;langue&gt;.txt disent toujours la même chose.
 */
public final class LangSource {

    private static final String VERSION = "VERSION";

    private LangSource() {
    }

    /** La source texte d'un SWF lang, sans son en-tête ni sa fin. */
    public static String toText(byte[] swf) {
        List<Statement> statements = new ArrayList<>(SwfScriptReader.read(swf));
        List<Statement> header = header(0);
        if (statements.size() > header.size() && statements.get(0).equals(header.get(0))
                && statements.get(1).equals(header.get(1))
                && statements.get(2) instanceof SetVariable version && version.name().equals(VERSION)) {
            statements.subList(0, header.size()).clear();
        }
        if (!statements.isEmpty() && statements.getLast().equals(footer())) {
            statements.removeLast();
        }
        return ScriptWriter.write(statements);
    }

    /** Le SWF lang d'une source texte, qui annonce la version donnée. */
    public static byte[] compile(String text, int version) {
        List<Statement> statements = new ArrayList<>(header(version));
        statements.addAll(ScriptReader.read(text));
        statements.add(footer());
        return SwfScriptWriter.write(statements);
    }

    private static List<Statement> header(int version) {
        return List.of(
                new SetVariable("FILE_BEGIN", new BooleanValue(true)),
                new Evaluate(new MethodCall(new Member(new Variable("System"), new StringValue("security")),
                        new StringValue("allowDomain"),
                        List.of(new Member(new Variable("_parent"), new StringValue("_url"))))),
                new SetVariable(VERSION, new IntegerValue(version)));
    }

    private static Statement footer() {
        return new SetVariable("FILE_END", new BooleanValue(true));
    }
}
