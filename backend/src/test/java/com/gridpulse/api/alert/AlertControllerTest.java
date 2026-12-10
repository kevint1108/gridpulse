package com.gridpulse.api.alert;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Integration test: alerts raised from the seed data, served as JSON. Simulator off for stable data.
 * Acknowledging changes server state, so each test gets a fresh application context.
 */
@SpringBootTest(properties = "gridpulse.simulator.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AlertControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listsActiveAlertsForTheSeedDataMostUrgentFirst() throws Exception {
        // Seed data: Loma Linda overload + overheat, Mentone outage (CRITICAL); San Bernardino, Colton load (WARNING)
        mvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$[2].severity").value("CRITICAL"))
                .andExpect(jsonPath("$[3].severity").value("WARNING"))
                .andExpect(jsonPath("$[4].severity").value("WARNING"))
                .andExpect(jsonPath("$[0].acknowledged").value(false))
                .andExpect(jsonPath("$[0].raisedAt").isString());
    }

    @Test
    void acknowledgingAnAlertRemovesItFromTheActiveList() throws Exception {
        String body = mvc.perform(get("/api/v1/alerts")).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$[0].id");

        mvc.perform(post("/api/v1/alerts/{id}/ack", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.acknowledged").value(true));

        mvc.perform(get("/api/v1/alerts"))
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].id", not(hasItem(id))));
    }

    @Test
    void acknowledgingAnUnknownAlertReturnsProblemDetail404() throws Exception {
        mvc.perform(post("/api/v1/alerts/alt-999/ack"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Alert not found"))
                .andExpect(jsonPath("$.alertId").value("alt-999"));
    }
}
