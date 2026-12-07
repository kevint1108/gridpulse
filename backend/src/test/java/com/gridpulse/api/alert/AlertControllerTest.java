package com.gridpulse.api.alert;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Integration test: alerts raised from the seed data, served as JSON. Simulator off for stable data. */
@SpringBootTest(properties = "gridpulse.simulator.enabled=false")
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
}
