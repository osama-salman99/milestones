package work.osmosis.milestones;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The stones still ahead stand in date order, and carrying one can never put it past another date. */
class DateOrderTest {

    private static final Path PAGE = Path.of("src/main/resources/static/index.html");

    @Test
    void stonesAheadStandInDateOrder() throws Exception {
        String page = Files.readString(PAGE);
        assertTrue(page.contains("var now = byDate("), "what is on now should stand in date order");
        assertTrue(page.contains("var wait = byDate(open.filter(later));"), "what starts later should stand in date order");
    }

    @Test
    void aCarriedStoneStopsAtAnotherDate() throws Exception {
        String page = Files.readString(PAGE);
        assertTrue(page.contains("(!m.start || !me.start || m.start === me.start)"), "a stone should not pass another date");
    }
}
