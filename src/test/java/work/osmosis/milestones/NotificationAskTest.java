package work.osmosis.milestones;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The ask for notifications. Inside the launcher the page looks like the home-screen app, but a frame can never be
 * given notifications, so the ask must not show there; elsewhere it is Health's slim line with a pill and a round ×.
 */
class NotificationAskTest {

    private static String page() throws Exception {
        return Files.readString(Path.of("src/main/resources/static/index.html"));
    }

    private static String setUpPush(String page) {
        int from = page.indexOf("function setUpPush() {");
        assertTrue(from >= 0, "the push set-up should still be there");
        return page.substring(from, page.indexOf("\n  }\n", from));
    }

    @Test
    void neverAsksInsideTheLauncher() throws Exception {
        String page = page();
        assertTrue(page.matches("(?s).*function framed\\(\\) \\{.{0,80}classList\\.contains\\('osmosis-framed'\\).{0,200}"
                + "/\\^osmosis-app:/\\.test\\(window\\.name\\) && window\\.top !== window\\.self.{0,40}catch \\(e\\) \\{ return true; \\}.*"),
                "framed() should spot the launcher's frame by its class or by the frame's name");
        String setUp = setUpPush(page);
        int framed = setUp.indexOf("if (framed()) { return; }");
        int granted = setUp.indexOf("Notification.permission === 'granted'");
        int ask = setUp.indexOf("askForPush(");
        assertTrue(framed > 0 && ask > framed, "inside the launcher the set-up should stop before any ask, including the 'off in Settings' one");
        assertTrue(granted > 0 && granted < framed, "the quiet re-subscribe for notifications already on should still run first");
    }

    @Test
    void theAskIsOneSlimLine() throws Exception {
        String page = page();
        assertTrue(page.contains("id=\"pushask\" class=\"pushask\" hidden"), "the ask should be the slim line");
        assertTrue(page.contains("class=\"shut\" id=\"pushlater\" type=\"button\" aria-label=\"Not now\""), "× should read Not now to a screen reader");
        assertTrue(page.contains("on.textContent = 'Turning on…';") && page.contains("'Notifications did not turn on'")
                && page.contains("on.textContent = failed ? 'Try again' : 'Turn on';"), "turning on and failing should say so");
        assertTrue(page.contains("var LATER_MS = 7 * 86400000;"), "Not now should hold for a week");
    }
}
