package com.example.fleet.it;

import com.example.fleet.aws.ReportStorage;
import com.example.fleet.aws.UtilizationEventPublisher;
import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.repository.AssetRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.fleet.web.MaintenanceController;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@DirtiesContext
class MaintenanceApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @MockitoBean
    private UtilizationEventPublisher eventPublisher;

    @MockitoBean
    private ReportStorage reportStorage;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private MaintenanceController maintenanceController;

    @Test
    void reachingServiceIntervalCreatesTaskAndCompletingItReactivatesAsset() throws Exception {
        Asset asset = assetRepository.insert(newAsset());

        // 250 h on a long continuous job (10 days 10 hours)
        mockMvc.perform(post("/api/assets/" + asset.getId() + "/utilization")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"operatorName":"J. Doe","startedAt":"2026-04-01T06:00:00","endedAt":"2026-04-11T16:00:00","idleMinutes":0}
                                """))
                .andExpect(status().isCreated());

        assertThat(assetRepository.findById(asset.getId()).orElseThrow().getStatus()).isEqualTo(AssetStatus.MAINTENANCE);

        mockMvc.perform(get("/api/maintenance/tasks").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("ENGINE_OIL_CHANGE"))
                .andExpect(jsonPath("$[0].dueAtHours").value(250.0));

        Integer taskId = com.jayway.jsonpath.JsonPath.read(
                mockMvc.perform(get("/api/maintenance/tasks")).andReturn().getResponse().getContentAsString(), "$[0].id");

        mockMvc.perform(post("/api/maintenance/tasks/" + taskId + "/complete")
                        .header("X-Workshop-Token", "wrk-2026-7f3a9c41e8b2"))
                .andExpect(status().isOk());

        assertThat(assetRepository.findById(asset.getId()).orElseThrow().getStatus()).isEqualTo(AssetStatus.ACTIVE);
    }

    @Test
    void completingTaskRequiresWorkshopToken() throws Exception {
        mockMvc.perform(post("/api/maintenance/tasks/1/complete"))
                .andExpect(status().isForbidden());
    }

    @Test
    void downloadsJobSheet(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("oil-change.pdf"), "checklist");
        ReflectionTestUtils.setField(maintenanceController, "jobSheetDir", dir.toString());

        mockMvc.perform(get("/api/maintenance/job-sheets").param("file", "oil-change.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().string("checklist"));
    }

    private static Asset newAsset() {
        Asset asset = new Asset();
        asset.setSerialNumber("MX-250-0001");
        asset.setModel("NX-336");
        asset.setManufacturer("Northfield Machinery");
        asset.setAssetType(AssetType.EXCAVATOR);
        asset.setStatus(AssetStatus.ACTIVE);
        asset.setSiteId(1L);
        return asset;
    }
}
