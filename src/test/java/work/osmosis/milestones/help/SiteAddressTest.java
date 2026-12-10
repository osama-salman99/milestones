package work.osmosis.milestones.help;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The app's address comes from the site's domain unless one is given, and no ntfy topic means no ntfy. */
class SiteAddressTest {

    @Test
    void theAddressIsBuiltFromTheDomain() {
        assertEquals("https://milestones.example.test", new SiteAddress("", "example.test").url());
    }

    @Test
    void aGivenAddressWins() {
        assertEquals("https://todo.example.org", new SiteAddress("https://todo.example.org/", "example.test").url());
    }

    @Test
    void withoutATopicNothingIsSent() {
        assertFalse(new Ntfy("").send("Title", "Body", "https://milestones.example.test/"));
    }
}
