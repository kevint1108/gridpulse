package com.gridpulse.api.asset;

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

/**
 * Integration test: real Spring context (controller, repository, exception handler, JSON),
 * simulated HTTP requests. Verifies the API contract the frontend relies on.
 */
@SpringBootTest (properties = "gridpulse.simulator.enabled=false") // disable the scheduled job for this test
class AssetControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listsAllAssetsSortedById() throws Exception {
        mvc.perform(get("/api/v1/assets"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(8)))
                .andExpect(jsonPath("$[0].id").value("fdr-201"))
                .andExpect(jsonPath("$[0].telemetry.voltageKv").value(12.1));
    }

    @Test
    void returnsOneAssetById() throws Exception {
        mvc.perform(get("/api/v1/assets/xfm-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Loma Linda Transformer T1"))
                .andExpect(jsonPath("$.type").value("TRANSFORMER"))
                .andExpect(jsonPath("$.location.longitude").value(-117.2612))
                .andExpect(jsonPath("$.telemetry.recordedAt").isString());
    }

    @Test
    void returnsProblemDetail404ForUnknownId() throws Exception {
        mvc.perform(get("/api/v1/assets/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Asset not found"))
                .andExpect(jsonPath("$.assetId").value("does-not-exist"));
    }
}
