package work.osmosis.milestones;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Adding a milestone puts the keyboard away, so the key that adds it reads Done, not Go. */
class ReturnKeyTest {

    @Test
    void theAddFieldsKeyReadsDone() throws Exception {
        String page = Files.readString(Path.of("src/main/resources/static/index.html"));
        assertTrue(page.matches("(?s).*id=\"add-title\"[^>]*enterkeyhint=\"done\".*"), "the add field's key should read Done");
        assertTrue(page.contains("form.addEventListener('submit', function (e) { e.preventDefault(); add(); input.blur(); });"),
                "adding should still put the keyboard away");
    }
}
