package io.github.javamastery.flagship.web;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Disabled("Implement CourseCors.forPort")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cors-test", "course.cors.ui-port=5173",
        "course.login.enabled=true", "course.alice.password=first-test", "course.bob.password=second-test"
})
@AutoConfigureMockMvc
class CourseCorsTest {
    private static final String UI = "http://127.0.0.1:5173";
    private static final String UPDATE = "/api/courses/JAVA-BASICS/lessons/basics-variables/progress";

    @Autowired MockMvc mvc;

    @Test
    void preflightDoesNotRequireLoginButProgressStillDoes() throws Exception {
        mvc.perform(options("/api/courses/catalog/explanations").header("Origin", UI)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Methods", "POST"));
        mvc.perform(options("/api/courses/JAVA-BASICS/stats/retry").header("Origin", UI)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Methods", "POST"));
        mvc.perform(options(UPDATE).header("Origin", UI)
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", UI))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Methods", "PUT"));
        mvc.perform(get("/api/courses/JAVA-BASICS/progress").header("Origin", UI))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", UI));
        mvc.perform(put(UPDATE).header("Origin", UI)).andExpect(status().isForbidden());
    }

    @Test
    void rejectsOtherOriginsMethodsAndHeaders() throws Exception {
        for (String origin : new String[]{"http://localhost:5173", "http://127.0.0.1:5174", "null"}) {
            mvc.perform(get("/api/session").header("Origin", origin))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }
        mvc.perform(options("/api/login").header("Origin", UI)
                .header("Access-Control-Request-Method", "PUT")).andExpect(status().isForbidden());
        mvc.perform(options(UPDATE).header("Origin", UI).header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "X-Other")).andExpect(status().isForbidden());
        assertThrows(IllegalArgumentException.class, () -> CourseCors.forPort(65536));
    }
}
