package work.osmosis.milestones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import eu.osmosis.auth.core.SsoCookie;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Who gets in: the owner everywhere, a guest of another app nowhere (the "no access" page, never the
 * login), a milestones:view user reads but changes nothing, and the public files stay public. Each test
 * uses its own guest name, because the wall remembers osmosis-auth's answer for 15 seconds.
 */
@SpringBootTest(properties = {
        "SSO_SIGNING_KEY=" + AccessTest.KEY,
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0",
        "milestones.notifications.enabled=false"
})
@AutoConfigureMockMvc
@Import(SampleList.class)
class AccessTest {

    static final String KEY = "access-test-key";
    static final FakeAuthServer AUTH = FakeAuthServer.start();

    @DynamicPropertySource
    static void lookup(DynamicPropertyRegistry registry) {
        registry.add("osmosis.auth.lookup-url", AUTH::url);
    }

    @AfterAll
    static void stop() {
        AUTH.close();
    }

    @Autowired
    MockMvc mvc;

    static final String[] PUBLIC_FILES = {"/sw.js", "/favicon.svg", "/favicon.png", "/apple-touch-icon.png",
            "/manifest.json", "/icon-192.png", "/icon-512.png", "/icon-maskable-512.png",
            "/startup-dark.png", "/app.css", "/brand.css", "/version"};

    private static Cookie owner() {
        return new Cookie(SsoCookie.NAME, TestCookies.v1(KEY, "owner", TestCookies.inAnHour()));
    }

    private static Cookie guest(String user) {
        return new Cookie(SsoCookie.NAME, TestCookies.v2(KEY, user, TestCookies.inAnHour()));
    }

    private static MockHttpServletRequestBuilder page(String path, Cookie c) {
        return get(path).cookie(c).accept(MediaType.TEXT_HTML, MediaType.ALL);
    }

    private static MockHttpServletRequestBuilder api(MockHttpServletRequestBuilder b, Cookie c) {
        return b.cookie(c).accept(MediaType.APPLICATION_JSON);
    }

    private static MockHttpServletRequestBuilder change(MockHttpServletRequestBuilder b, Cookie c, String body) {
        return b.cookie(c).with(csrf()).accept(MediaType.APPLICATION_JSON)
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String list() throws Exception {
        return mvc.perform(api(get("/api/milestones"), owner())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void theOwnerGetsEverythingWithoutAskingOsmosisAuth() throws Exception {
        mvc.perform(page("/", owner())).andExpect(status().isOk());
        mvc.perform(page("/index.html", owner())).andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Milestones")));
        for (String path : new String[] {"/api/milestones", "/api/csrf", "/api/push/key"}) {
            mvc.perform(api(get(path), owner())).andExpect(status().isOk());
        }
        String added = mvc.perform(change(post("/api/milestones"), owner(), "{\"title\":\"Owner was here\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones[6].title").value("Owner was here"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(added, "$.milestones[6].id")).longValue();
        mvc.perform(change(delete("/api/milestones/" + id), owner(), ""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestones", hasSize(6)));
        assertThat(AUTH.hits("owner")).isZero();
    }

    @Test
    void aGuestOfAnotherAppSeesTheNoAccessPageNeverTheLogin() throws Exception {
        AUTH.grant("notes-guest", "notes:edit");
        String html = mvc.perform(page("/", guest("notes-guest")))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("<h1>Milestones</h1>", "Ask the owner for access.",
                "https://auth.example.test/logout?next=", "Sign out");

        for (MockHttpServletRequestBuilder r : new MockHttpServletRequestBuilder[] {
                api(get("/api/milestones"), guest("notes-guest")),
                api(get("/api/push/key"), guest("notes-guest")),
                api(get("/api/csrf"), guest("notes-guest")),
                api(get("/osmosis/me"), guest("notes-guest")),
                change(post("/api/milestones"), guest("notes-guest"), "{\"title\":\"Sneaky\"}")}) {
            mvc.perform(r)
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Location"))
                    .andExpect(content().json("{\"error\":\"no access\"}", JsonCompareMode.STRICT));
        }
        // Their phone still gets the public files the home-screen app loads.
        mvc.perform(get("/sw.js").cookie(guest("notes-guest"))).andExpect(status().isOk());
        assertThat(list()).doesNotContain("Sneaky");
    }

    @Test
    void aViewerReadsTheListButCannotChangeIt() throws Exception {
        AUTH.grant("viewer", "milestones:view", "notes:edit");
        String before = list();
        long id = ((Number) JsonPath.read(before, "$.milestones[0].id")).longValue();
        long stepId = ((Number) JsonPath.read(before, "$.milestones[0].steps[0].id")).longValue();

        mvc.perform(page("/", guest("viewer"))).andExpect(status().isOk());
        mvc.perform(api(get("/api/milestones"), guest("viewer")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestones", hasSize(6)));
        mvc.perform(api(get("/api/push/key"), guest("viewer"))).andExpect(status().isOk());
        mvc.perform(api(get("/api/csrf"), guest("viewer"))).andExpect(status().isOk());
        mvc.perform(api(get("/osmosis/me"), guest("viewer")))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"user\":\"viewer\",\"owner\":false,\"privileges\":[\"milestones:view\"]}",
                        JsonCompareMode.STRICT));

        for (MockHttpServletRequestBuilder r : new MockHttpServletRequestBuilder[] {
                change(post("/api/milestones"), guest("viewer"), "{\"title\":\"Sneaky\"}"),
                change(patch("/api/milestones/" + id), guest("viewer"), "{\"title\":\"Sneaky\"}"),
                change(delete("/api/milestones/" + id), guest("viewer"), ""),
                change(post("/api/milestones/order"), guest("viewer"), "{\"ids\":[]}"),
                change(post("/api/milestones/" + id + "/steps"), guest("viewer"), "{\"title\":\"Sneaky\"}"),
                change(post("/api/milestones/" + id + "/steps/order"), guest("viewer"), "{\"ids\":[]}"),
                change(patch("/api/steps/" + stepId), guest("viewer"), "{\"done\":true}"),
                change(delete("/api/steps/" + stepId), guest("viewer"), ""),
                change(put("/api/push/subscription"), guest("viewer"),
                        "{\"endpoint\":\"https://web.push.apple.com/x\",\"keys\":{\"p256dh\":\"a\",\"auth\":\"b\"}}")}) {
            mvc.perform(r)
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Location"))
                    .andExpect(content().json("{\"error\":\"forbidden\"}", JsonCompareMode.STRICT));
        }
        assertThat(list()).isEqualTo(before);
    }

    @Test
    void anEditorCanChangeTheList() throws Exception {
        AUTH.grant("editor", "milestones:view", "milestones:edit");
        String added = mvc.perform(change(post("/api/milestones"), guest("editor"), "{\"title\":\"Shared one\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones[6].title").value("Shared one"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(added, "$.milestones[6].id")).longValue();
        mvc.perform(change(delete("/api/milestones/" + id), guest("editor"), ""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestones", hasSize(6)));
    }

    @Test
    void thePublicFilesAnswerAnyoneAndTheRestStillAsksForTheLogin() throws Exception {
        for (String path : PUBLIC_FILES) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        for (String path : new String[] {"/", "/index.html", "/api/milestones", "/api/csrf", "/api/push/key",
                "/osmosis/me", "/nothing-here"}) {
            mvc.perform(get(path))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", startsWith("https://auth.example.test/?next=")));
        }
    }
}
