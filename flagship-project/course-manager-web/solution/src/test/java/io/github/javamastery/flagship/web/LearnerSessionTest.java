package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:learner-test", "course.stats.enabled=false",
        "course.login.enabled=true", "course.alice.password=first-test", "course.bob.password=second-test"
})
@AutoConfigureMockMvc
class LearnerSessionTest {
    private static final String PROGRESS = "/api/courses/JAVA-BASICS/progress";
    private static final String UPDATE = "/api/courses/JAVA-BASICS/lessons/basics-variables/progress";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;

    private String token(MockHttpSession session) throws Exception {
        var response = mvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true))
                .andReturn().getResponse();
        return mapper.readTree(response.getContentAsString()).get("csrf").asText();
    }

    private MockHttpSession login(String name, String password) throws Exception {
        var session = new MockHttpSession();
        mvc.perform(post("/api/login").session(session).header("X-CSRF-TOKEN", token(session))
                .param("username", name).param("password", password)).andExpect(status().isNoContent());
        mvc.perform(get("/api/session").session(session)).andExpect(jsonPath("$.username").value(name));
        return session;
    }

    @Test
    void explanationsRequireLoginAndCsrfAndDefaultToLocalEvidence() throws Exception {
        String url = "/api/courses/catalog/explanations";
        var guest = new MockHttpSession();
        mvc.perform(post(url).session(guest).header("X-CSRF-TOKEN", token(guest))
                .contentType("text/plain;charset=UTF-8").content("数组下标")).andExpect(status().isUnauthorized());
        var alice = login("alice", "first-test");
        mvc.perform(post(url).session(alice).contentType("text/plain;charset=UTF-8").content("数组下标"))
                .andExpect(status().isForbidden());
        mvc.perform(post(url).session(alice).header("X-CSRF-TOKEN", token(alice))
                        .contentType("text/plain;charset=UTF-8").content("数组下标"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISABLED"))
                .andExpect(jsonPath("$.evidence.source.lesson").value("数组"));
    }

    @Test
    void doesNotShareSessionWithAnotherOriginByDefault() throws Exception {
        mvc.perform(get("/api/session").header("Origin", "http://127.0.0.1:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void rejectsAnonymousProgressBadCredentialsAndMissingTokens() throws Exception {
        mvc.perform(get("/api/courses")).andExpect(status().isOk());
        mvc.perform(get(PROGRESS)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/courses/catalog/notices")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/courses/JAVA-BASICS/stats")).andExpect(status().isUnauthorized());
        var guest = new MockHttpSession();
        mvc.perform(post("/api/login").session(guest).param("username", "alice")
                .param("password", "wrong").header("X-CSRF-TOKEN", token(guest)))
                .andExpect(status().isUnauthorized());
        mvc.perform(put(UPDATE).session(login("alice", "first-test"))
                .contentType("application/json").content("{\"completed\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void isolatesReadsWritesAndDeletesEvenWithSpoofedLearner() throws Exception {
        var alice = login("alice", "first-test");
        var bob = login("bob", "second-test");
        update(alice, true);
        mvc.perform(get(PROGRESS).session(bob).param("learner", "alice"))
                .andExpect(jsonPath("$.completionPercent").value(0));
        update(bob, true);
        update(bob, false);
        mvc.perform(get(PROGRESS).session(bob)).andExpect(jsonPath("$.completionPercent").value(0));
        mvc.perform(get(PROGRESS).session(alice)).andExpect(jsonPath("$.completionPercent").value(50));
        mvc.perform(post("/api/logout").session(alice).header("X-CSRF-TOKEN", token(alice)))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertTrue(alice.isInvalid());
        mvc.perform(get(PROGRESS).session(login("alice", "first-test")))
                .andExpect(jsonPath("$.completionPercent").value(50));
    }

    @Test
    void retryRequiresTheOwnerTokenAndCurrentFailure() throws Exception {
        var alice = login("alice", "first-test");
        var bob = login("bob", "second-test");
        String path = "/api/courses/JAVA-CORE/stats";
        jdbc.update("""
                INSERT INTO progress_stats (learner, course_code, state, attempts)
                VALUES ('alice', 'JAVA-CORE', 'FAILED', 3)
                """);
        var response = mvc.perform(get(path).session(alice)).andExpect(status().isOk())
                .andReturn().getResponse();
        String revision = mapper.readTree(response.getContentAsString()).get("failedRevision").asText();
        String retry = path + "/retry";
        mvc.perform(post(retry).session(alice).param("revision", revision)).andExpect(status().isForbidden());
        mvc.perform(post(retry).session(bob).header("X-CSRF-TOKEN", token(bob))
                .param("learner", "alice").param("revision", revision)).andExpect(status().isConflict());
        mvc.perform(post(retry).session(alice).header("X-CSRF-TOKEN", token(alice))
                .param("revision", "invalid")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_revision"));
        mvc.perform(post(retry).session(alice).header("X-CSRF-TOKEN", token(alice))
                .param("revision", revision)).andExpect(status().isAccepted());
        mvc.perform(post(retry).session(alice).header("X-CSRF-TOKEN", token(alice))
                .param("revision", revision)).andExpect(status().isConflict());
        mvc.perform(get(path).session(alice)).andExpect(jsonPath("$.state").value("PENDING"))
                .andExpect(jsonPath("$.attempts").value(0)).andExpect(jsonPath("$.failedRevision").doesNotExist());
    }

    private void update(MockHttpSession session, boolean completed) throws Exception {
        mvc.perform(put(UPDATE).session(session).header("X-CSRF-TOKEN", token(session))
                .contentType("application/json").content("{\"learner\":\"alice\",\"completed\":" + completed + "}"))
                .andExpect(status().isNoContent());
    }
}
