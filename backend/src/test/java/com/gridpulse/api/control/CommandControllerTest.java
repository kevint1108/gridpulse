package com.gridpulse.api.control;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Integration test for POST /api/v1/assets/{id}/commands. Simulator off for stable data;
 * commands change server state, so each test gets a fresh application context.
 */
@SpringBootTest(properties = "gridpulse.simulator.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CommandControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions send(String assetId, String json) throws Exception {
        return mvc.perform(post("/api/v1/assets/{id}/commands", assetId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Test
    void openBreakerTakesTheAssetOfflineAndRaisesAnOutageAlert() throws Exception {
        send("sub-001", "{\"type\": \"OPEN_BREAKER\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sub-001"))
                .andExpect(jsonPath("$.status").value("OFFLINE"))
                .andExpect(jsonPath("$.telemetry.voltageKv").value(0.0))
                .andExpect(jsonPath("$.telemetry.loadPercent").value(0.0));

        mvc.perform(get("/api/v1/assets/sub-001"))
                .andExpect(jsonPath("$.status").value("OFFLINE"));
        mvc.perform(get("/api/v1/alerts"))
                .andExpect(jsonPath("$[?(@.assetId == 'sub-001')].severity").value("CRITICAL"));
    }

    @Test
    void closeBreakerReEnergizesTheAssetAtItsNominalVoltage() throws Exception {
        send("sub-001", "{\"type\": \"OPEN_BREAKER\"}");

        send("sub-001", "{\"type\": \"CLOSE_BREAKER\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NORMAL"))
                .andExpect(jsonPath("$.telemetry.voltageKv").value(115.0))
                .andExpect(jsonPath("$.telemetry.loadPercent").value(60.0));
    }

    @Test
    void resetReturnsAFaultedAssetToNormalAndClearsItsAlerts() throws Exception {
        send("xfm-101", "{\"type\": \"RESET\"}") // Loma Linda starts CRITICAL (108% load, 112 C)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NORMAL"))
                .andExpect(jsonPath("$.telemetry.voltageKv").value(12.47))
                .andExpect(jsonPath("$.telemetry.loadPercent").value(55.0));

        mvc.perform(get("/api/v1/alerts"))
                .andExpect(jsonPath("$[?(@.assetId == 'xfm-101')]").isEmpty());
    }

    @Test
    void unknownCommandReturnsProblemDetail400() throws Exception {
        send("sub-001", "{\"type\": \"SELF_DESTRUCT\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void missingCommandTypeReturnsProblemDetail400() throws Exception {
        send("sub-001", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void malformedJsonReturnsProblemDetail400() throws Exception {
        send("sub-001", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unknownAssetReturnsProblemDetail404() throws Exception {
        send("does-not-exist", "{\"type\": \"OPEN_BREAKER\"}")
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Asset not found"))
                .andExpect(jsonPath("$.assetId").value("does-not-exist"));
    }
}
