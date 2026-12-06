package work.osmosis.milestones;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Adding a milestone or renaming one puts the keyboard away, so the key for it reads Done, not Go or return. */
class ReturnKeyTest {

    @Test
    void theAddFieldsKeyReadsDone() throws Exception {
        String page = Files.readString(Path.of("src/main/resources/static/index.html"));
        assertTrue(page.matches("(?s).*id=\"add-title\"[^>]*enterkeyhint=\"done\".*"), "the add field's key should read Done");
        assertTrue(page.matches("(?s).*\\$\\('add'\\)\\.addEventListener\\('submit', function \\(e\\) \\{.{0,300}?input\\.blur\\(\\);.*"),
                "adding should still put the keyboard away");
        assertTrue(page.contains("input.setAttribute('aria-label', 'Name');") && page.contains("input.maxLength = 200;\n    input.enterKeyHint = 'done';"),
                "a rename's key should read Done");
    }
}
