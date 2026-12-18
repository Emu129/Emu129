package fr.emu129.infrastructure.lang.script;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.infrastructure.lang.script.Expression.DoubleValue;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.Member;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;

class ScriptRoundTripTest {

    private static final String SAMPLE = String.join("\n",
            "I = new Object();",
            "I.u = new Array();",
            "I.u[311] = {n: \"Eau \\\"trouble\\\"\\n\\\\ ok\", t: 15, ep: -1, w: 0.25, big: 1.0E-7, x: null,"
                    + " y: undefined, z: [], o: {}, k: [\"a\", [1, 2], {b: false}], \"not an id\": 1, 5: true};",
            "AUEC[\"SPEAKING_ITEMS_3\\n\"] = 760;",
            "C.SPEAKING_ITEMS_MSG_COUNT_DELTA = Number(0.2);",
            "C.NAN = NaN;",
            "C.INF = [Infinity, -Infinity, -0.0];",
            "System.security.allowDomain(_parent._url);",
            "M[\"é\"] = \"\\u0001\";",
            "");

    @Test
    void textIsWrittenBackIdentically() {
        assertThat(ScriptWriter.write(ScriptReader.read(SAMPLE))).isEqualTo(SAMPLE);
    }

    @Test
    void swfGivesBackTheSameStatements() {
        List<Statement> statements = ScriptReader.read(SAMPLE);

        assertThat(SwfScriptReader.read(SwfScriptWriter.write(statements))).isEqualTo(statements);
    }

    @Test
    void commentsAndBlankLinesAreAllowed() {
        assertThat(ScriptReader.read("// note\n\n  A = 1; // fin\r\nB = \"//\";\n"))
                .hasSize(2)
                .last().isEqualTo(new Statement.SetVariable("B", new StringValue("//")));
    }

    @Test
    void integersAndDoublesStayDistinct() {
        assertThat(ScriptReader.read("A = 30;\nB = 30.0;\n")).containsExactly(
                new Statement.SetVariable("A", new IntegerValue(30)),
                new Statement.SetVariable("B", new DoubleValue(30.0)));
    }

    @Test
    void aFullConstantPoolStartsANewDoAction() {
        List<Statement> statements = new ArrayList<>();
        String padding = "x".repeat(200);
        for (int i = 0; i < 1_000; i++) {
            statements.add(new SetMember(new Member(new Variable("T"), new StringValue("s")), new IntegerValue(i),
                    new StringValue(i + padding)));
        }

        byte[] swf = SwfScriptWriter.write(statements);

        assertThat(SwfScriptReader.read(swf)).isEqualTo(statements);
        assertThat(new String(swf, StandardCharsets.ISO_8859_1)).startsWith("CWS");
    }

    @Test
    void errorsGiveTheLine() {
        assertThatThrownBy(() -> ScriptReader.read("A = 1;\nB = \"open;\n"))
                .hasMessageContaining("line 2");
        assertThatThrownBy(() -> ScriptReader.read("A = 1;\n1 = 2;\n"))
                .hasMessageContaining("line 2");
    }
}
