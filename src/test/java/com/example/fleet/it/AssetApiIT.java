package com.example.fleet.it;

import com.example.fleet.aws.ReportStorage;
import com.example.fleet.aws.UtilizationEventPublisher;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import com.jayway.jsonpath.JsonPath;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "fleet.telematics.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
@DirtiesContext
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AssetApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @MockitoBean
    private UtilizationEventPublisher eventPublisher;

    @MockitoBean
    private ReportStorage reportStorage;

    @Autowired
    private MockMvc mockMvc;

    private static Integer assetId;

    @Test
    @Order(1)
    void createsAsset() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "serialNumber": "NX336-IT-0001",
                                  "model": "NX-336",
                                  "manufacturer": "Northfield Machinery",
                                  "assetType": "EXCAVATOR",
                                  "hourlyRate": 145.5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        assetId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    @Test
    @Order(2)
    void getsAsset() throws Exception {
        mockMvc.perform(get("/api/assets/" + assetId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serialNumber").value("NX336-IT-0001"));
    }

    @Test
    @Order(3)
    void searchesAssets() throws Exception {
        mockMvc.perform(get("/api/assets/search").param("q", "NX").param("sortBy", "serial_number"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @Order(4)
    void updatesAsset() throws Exception {
        mockMvc.perform(put("/api/assets/" + assetId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "serialNumber": "NX336-IT-0001",
                                  "model": "NX-336",
                                  "manufacturer": "Northfield Machinery",
                                  "assetType": "EXCAVATOR",
                                  "status": "MAINTENANCE",
                                  "hourlyRate": 145.5,
                                  "totalEngineHours": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MAINTENANCE"));
    }

    @Test
    @Order(5)
    void transfersAssetToSite() throws Exception {
        mockMvc.perform(post("/api/assets/" + assetId + "/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toSiteId": 1, "reason": "Pit expansion"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteId").value(1));
    }

    @Test
    @Order(6)
    void rejectsInvalidUtilizationPayload() throws Exception {
        mockMvc.perform(post("/api/assets/" + assetId + "/utilization")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @Order(7)
    void unknownAssetReturnsEmptyBody() throws Exception {
        mockMvc.perform(get("/api/assets/987654"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }
}
