package com.example.fleet.web;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.service.AssetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssetController.class)
class AssetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssetService assetService;

    @MockitoBean
    private CacheManager cacheManager; // otherwise the context does not start

    @Test
    void returnsAsset() throws Exception {
        when(assetService.getAsset(1L)).thenReturn(asset());

        mockMvc.perform(get("/api/assets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serialNumber").value("SN-1"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void returnsEmptyResponseForUnknownAsset() throws Exception {
        when(assetService.getAsset(99L)).thenReturn(null);

        mockMvc.perform(get("/api/assets/99"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    void createsAsset() throws Exception {
        when(assetService.createAsset(any())).thenReturn(asset());

        mockMvc.perform(post("/api/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serialNumber":"SN-1","model":"NX-336","manufacturer":"Northfield Machinery","assetType":"EXCAVATOR"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    private static Asset asset() {
        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSerialNumber("SN-1");
        asset.setModel("NX-336");
        asset.setManufacturer("Northfield Machinery");
        asset.setAssetType(AssetType.EXCAVATOR);
        asset.setStatus(AssetStatus.ACTIVE);
        return asset;
    }
}
