package work.osmosis.milestones;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import eu.osmosis.auth.core.SsoCookie;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The contract's owner cookie, once the sign-in service says it is the owner's, opens everything. A real
 * guest cookie the sign-in service does not know, and cookies signed the wrong way for their name, are
 * refused by it and go to the login.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "management.server.port=0",
        "milestones.notifications.enabled=false"
})
@AutoConfigureMockMvc
@Import(SampleList.class)
class OwnerTest extends WithSignInService {

    /** The contract's test vectors (key test-signing-key-0123456789, owner owner, exp 4102444800). */
    static final String OWNER_V1 = "b3duZXI6NDEwMjQ0NDgwMDo0N2RlODcxNDA1MmFlN2VmMzgxMWQ1M2YwMWQ1ZmRmMWMyNGE1ZDc0MThjZjBmYmEzYWFjMTMyNjg5NjFjNzNh";
    static final String ALICE_V2 = "YWxpY2U6NDEwMjQ0NDgwMDoyOGY1NWQxMWYwODFlNmIzMGMzM2M1YzUwNDZlMjQ3NmRhNmE2MGQ3MGMyMTY5NjEwNzljYzgwOTU2MTc2NjU1";
    static final String V1_ON_ALICE = "YWxpY2U6NDEwMjQ0NDgwMDo1Zjk1MTU2YTY1YzEzNGZhNTUyMjdiZDk3NzUwMmIxZmM4MjljNTkyNDQ4YjhiNzJkMWM1MGZhMTQ3ODMyMjFm";
    static final String V2_ON_OWNER = "b3duZXI6NDEwMjQ0NDgwMDowNzY0NzgwODRmMjdiM2IzZjE1MmM2YmVmZDM3ZTUwNWE0NWYzMmE5NDdhMGQ2NDFjYjY3Y2ZkMjFhYzhiZDI3";

    @Autowired
    MockMvc mvc;

    private static Cookie cookie(String value) {
        return new Cookie(SsoCookie.NAME, value);
    }

    @Test
    void theOwnersCookieOpensEverything() throws Exception {
        Cookie owner = cookie(OWNER_V1);
        mvc.perform(get("/").cookie(owner).accept(MediaType.TEXT_HTML)).andExpect(status().isOk());
        for (String path : new String[] {"/api/milestones", "/api/csrf", "/api/push/key"}) {
            mvc.perform(get(path).cookie(owner).accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk());
        }
        String added = mvc.perform(post("/api/milestones").cookie(owner).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Still mine\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones[6].title").value("Still mine"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(added, "$.milestones[6].id")).longValue();
        mvc.perform(delete("/api/milestones/" + id).cookie(owner).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestones", hasSize(6)));
    }

    @Test
    void aGuestTheSignInServiceDoesNotKnowGoesToTheLogin() throws Exception {
        mvc.perform(get("/").cookie(cookie(ALICE_V2)).accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://auth.example.test/?next=")));
    }

    @Test
    void forgedCookiesAreNobody() throws Exception {
        for (String forged : new String[] {V1_ON_ALICE, V2_ON_OWNER}) {
            mvc.perform(get("/api/milestones").cookie(cookie(forged)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", startsWith("https://auth.example.test/?next=")));
        }
    }
}
