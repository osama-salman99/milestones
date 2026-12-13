package work.osmosis.milestones;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.osmosis.auth.core.SsoCookie;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The sign-in service cannot be reached and has never vouched for these cookies: nobody is signed in, the
 * owner's cookie included, because only the sign-in service can tell a real cookie from a forged one. The
 * home-screen files stay open. (A cookie it vouched for before it went away keeps working for a while:
 * auth-core's own tests cover that.)
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0",
        "milestones.notifications.enabled=false"
})
@AutoConfigureMockMvc
class SignInServiceDownTest {

    @DynamicPropertySource
    static void lookupIsDown(DynamicPropertyRegistry registry) throws IOException {
        int closed;
        try (ServerSocket s = new ServerSocket(0)) {
            closed = s.getLocalPort();
        }
        registry.add("osmosis.auth.lookup-url", () -> "http://127.0.0.1:" + closed + "/api/me");
    }

    @Autowired
    MockMvc mvc;

    @Test
    void cookiesNobodyVouchedForGoToTheLogin() throws Exception {
        for (String cookie : new String[] {OwnerTest.OWNER_V1, OwnerTest.ALICE_V2}) {
            mvc.perform(get("/").cookie(new Cookie(SsoCookie.NAME, cookie)).accept(MediaType.TEXT_HTML))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", startsWith("https://auth.example.test/?next=")));
        }
    }

    @Test
    void theHomeScreenFilesStayOpen() throws Exception {
        for (String path : new String[] {"/manifest.json", "/favicon.svg", "/version"}) {
            mvc.perform(get(path).cookie(new Cookie(SsoCookie.NAME, OwnerTest.OWNER_V1))).andExpect(status().isOk());
        }
    }
}
