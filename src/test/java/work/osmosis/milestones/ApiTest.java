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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import work.osmosis.milestones.domain.MilestoneRepository;

@SpringBootTest(properties = {
        "SSO_SIGNING_KEY=test-signing-key",
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    StarterList starterList;

    @Autowired
    MilestoneRepository milestones;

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
    void aNewListStartsWithTheStarterMilestonesInOrder() throws Exception {
        mvc.perform(get("/api/milestones").cookie(SIGNED_IN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones", hasSize(6)))
                .andExpect(jsonPath("$.milestones[0].title").value("Learn to sail"))
                .andExpect(jsonPath("$.milestones[0].steps[*].title").value(
                        org.hamcrest.Matchers.contains("Find a club", "Book a lesson", "Read up on knots")))
                .andExpect(jsonPath("$.milestones[5].title").value("Fix the garden gate"));
    }

    @Test
    void theStarterListIsNeverAddedTwice() throws Exception {
        milestones.deleteAll();
        starterList.run(null);
        mvc.perform(get("/api/milestones").cookie(SIGNED_IN))
                .andExpect(jsonPath("$.milestones", hasSize(0)));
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
                .andReturn().getResponse().getContentAsString();
        long stepId = idOf(stepped, "$.milestones[6].steps[0].id");

        mvc.perform(json(patch("/api/steps/" + stepId), "{\"done\":true}"))
                .andExpect(jsonPath("$.milestones[6].steps[0].done").value(true));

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
    void movingSwapsWithTheNeighbour() throws Exception {
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        long second = idOf(list, "$.milestones[1].id");
        mvc.perform(json(post("/api/milestones/" + second + "/move"), "{\"by\":-1}"))
                .andExpect(jsonPath("$.milestones[0].title").value("Paint the hallway"))
                .andExpect(jsonPath("$.milestones[1].title").value("Learn to sail"));
        // Already at the top: nothing changes.
        mvc.perform(json(post("/api/milestones/" + second + "/move"), "{\"by\":-1}"))
                .andExpect(jsonPath("$.milestones[0].title").value("Paint the hallway"));
    }

    @Test
    void movingSkipsOverMilestonesThatStartLater() throws Exception {
        String list = mvc.perform(get("/api/milestones").cookie(SIGNED_IN)).andReturn().getResponse().getContentAsString();
        long second = idOf(list, "$.milestones[1].id");
        long third = idOf(list, "$.milestones[2].id");
        mvc.perform(json(patch("/api/milestones/" + second), "{\"start\":\"2099-01-01\"}"));
        // "Paint the hallway" starts later, so the page shows it lower; "Plan a summer trip" moves
        // up past it to swap with "Learn to sail", its neighbour on the page.
        mvc.perform(json(post("/api/milestones/" + third + "/move"), "{\"by\":-1}"))
                .andExpect(jsonPath("$.milestones[0].title").value("Plan a summer trip"))
                .andExpect(jsonPath("$.milestones[1].title").value("Paint the hallway"))
                .andExpect(jsonPath("$.milestones[2].title").value("Learn to sail"));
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
