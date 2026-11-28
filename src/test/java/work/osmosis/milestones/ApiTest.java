package work.osmosis.milestones;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import eu.osmosis.auth.core.SsoCookie;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
        "SSO_SIGNING_KEY=test-signing-key",
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0"
})
@AutoConfigureMockMvc
@Import(SampleList.class)
class ApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ApplicationContext context;

    /**
     * Every test starts on a brand-new database, exactly as the app finds one on its first start:
     * every table emptied, then the same start-up steps run again (the sample list and the like).
     * This used to restart the whole app after each test instead, which cost ~1.5 s a test.
     */
    @BeforeEach
    void freshDatabase() throws Exception {
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        for (String table : jdbc.queryForList("SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES"
                + " WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_TYPE = 'BASE TABLE'", String.class)) {
            jdbc.execute("TRUNCATE TABLE \"" + table + "\" RESTART IDENTITY");
        }
        jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
        var startup = new ArrayList<>(context.getBeansOfType(ApplicationRunner.class).values());
        AnnotationAwareOrderComparator.sort(startup);
        for (ApplicationRunner step : startup) {
            step.run(new DefaultApplicationArguments());
        }
    }

    private static final Cookie SIGNED_IN = new Cookie(SsoCookie.NAME,
            SsoCookie.mint("test-signing-key", "owner", System.currentTimeMillis() / 1000 + 3600));

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.cookie(SIGNED_IN).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private long idOf(String response, String path) {
        return ((Number) JsonPath.read(response, path)).longValue();
    }

    @Test
    void theListIsBehindTheLogin() throws Exception {
        mvc.perform(get("/api/milestones"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://auth.example.test/")));
    }

    @Test
    void aMilestoneCanBeAddedSteppedThroughAndReached() throws Exception {
        String added = mvc.perform(json(post("/api/milestones"), "{\"title\":\"  Repaint   the bench \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones", hasSize(7)))
                .andExpect(jsonPath("$.milestones[6].title").value("Repaint the bench"))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(added, "$.milestones[6].id");

        String stepped = mvc.perform(json(post("/api/milestones/" + id + "/steps"), "{\"title\":\"Book appointment\"}"))
                .andExpect(jsonPath("$.milestones[6].steps[0].title").value("Book appointment"))
                .andExpect(jsonPath("$.milestones[6].steps[0].done").value(false))
                .andExpect(jsonPath("$.milestones[6].steps[0].createdAt").isString())
                .andReturn().getResponse().getContentAsString();
        long stepId = idOf(stepped, "$.milestones[6].steps[0].id");

        mvc.perform(json(patch("/api/steps/" + stepId), "{\"done\":true}"))
                .andExpect(jsonPath("$.milestones[6].steps[0].done").value(true))
                .andExpect(jsonPath("$.milestones[6].steps[0].doneAt").isString());

        mvc.perform(json(patch("/api/milestones/" + id), "{\"reached\":true}"))
                .andExpect(jsonPath("$.milestones[6].reachedAt").isString());

        mvc.perform(json(delete("/api/steps/" + stepId), ""))
                .andExpect(jsonPath("$.milestones[6].steps", hasSize(0)));

        mvc.perform(json(delete("/api/milestones/" + id), ""))
                .andExpect(jsonPath("$.milestones", hasSize(6)));
    }

    @Test
    void aStartDateCanBeSetAndCleared() throws Exception {
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        long first = idOf(list, "$.milestones[0].id");
        mvc.perform(json(patch("/api/milestones/" + first), "{\"start\":\"2026-11-02\"}"))
                .andExpect(jsonPath("$.milestones[0].start").value("2026-11-02"));
        mvc.perform(json(patch("/api/milestones/" + first), "{\"start\":\"\"}"))
                .andExpect(jsonPath("$.milestones[0].start").value(nullValue()));
        mvc.perform(json(patch("/api/milestones/" + first), "{\"start\":\"next week\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void theOrderLeftByDraggingIsKept() throws Exception {
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        long first = idOf(list, "$.milestones[0].id");
        long second = idOf(list, "$.milestones[1].id");
        long third = idOf(list, "$.milestones[2].id");
        // The first one dragged to below the third; any not named keep their order after these.
        mvc.perform(json(post("/api/milestones/order"), "{\"ids\":[" + second + "," + third + "," + first + "]}"))
                .andExpect(jsonPath("$.milestones[0].title").value("Paint the hallway"))
                .andExpect(jsonPath("$.milestones[1].title").value("Plan a summer trip"))
                .andExpect(jsonPath("$.milestones[2].title").value("Learn to sail"));
        mvc.perform(get("/api/milestones").cookie(SIGNED_IN))
                .andExpect(jsonPath("$.milestones[2].title").value("Learn to sail"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void theStonesOrderLeftByDraggingIsKept() throws Exception {
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> withStones = JsonPath.read(list, "$.milestones[?(@.steps.length() >= 3)]");
        Map<String, Object> m = withStones.get(0);
        List<Map<String, Object>> stones = (List<Map<String, Object>>) m.get("steps");
        Object a = stones.get(0).get("id"), b = stones.get(1).get("id"), c = stones.get(2).get("id");
        String path = "$.milestones[?(@.id == " + m.get("id") + ")].steps[*].title";
        List<Object> titles = stones.stream().map(s -> s.get("title")).toList();
        // The third one dragged to the top; any not named keep their order after these.
        List<Object> expected = new java.util.ArrayList<>(List.of(titles.get(2), titles.get(0), titles.get(1)));
        expected.addAll(titles.subList(3, titles.size()));
        mvc.perform(json(post("/api/milestones/" + m.get("id") + "/steps/order"), "{\"ids\":[" + c + "," + a + "," + b + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(path).value(expected));
        mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andExpect(jsonPath(path).value(expected));
        mvc.perform(json(post("/api/milestones/999999/steps/order"), "{\"ids\":[]}")).andExpect(status().isNotFound());
    }

    @Test
    void aBlankTitleOrBadDateIsRefused() throws Exception {
        mvc.perform(json(post("/api/milestones"), "{\"title\":\"   \"}")).andExpect(status().isBadRequest());
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        long first = idOf(list, "$.milestones[0].id");
        mvc.perform(json(patch("/api/milestones/" + first), "{\"start\":\"31/12/2026\"}")).andExpect(status().isBadRequest());
        mvc.perform(json(patch("/api/milestones/999999"), "{\"title\":\"x\"}")).andExpect(status().isNotFound());
    }

    @Test
    void changesWithoutTheCsrfTokenAreRefused() throws Exception {
        mvc.perform(post("/api/milestones").cookie(SIGNED_IN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\"}"))
                .andExpect(status().isForbidden());
    }
}
