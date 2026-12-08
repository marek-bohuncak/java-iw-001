package com.example.fleet.service;

import com.example.fleet.aws.ReportStorage;
import com.example.fleet.domain.Asset;
import com.example.fleet.domain.Site;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.UtilizationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private UtilizationRepository utilizationRepository;

    @Mock
    private ReportStorage reportStorage;

    @Mock
    private SiteCache siteCache;

    @InjectMocks
    private ReportService reportService;

    @Test
    void generatesCsvAndUploadsIt() {
        Site site = new Site();
        site.setId(1L);
        site.setName("Pilbara North Pit");
        Asset asset = new Asset();
        asset.setId(7L);
        asset.setSerialNumber("SN-7");
        asset.setModel("NX-336");

        when(siteCache.get(1L)).thenReturn(site);
        when(assetRepository.findBySite(1L)).thenReturn(List.of(asset));
        when(utilizationRepository.findByAsset(7L)).thenReturn(List.of(new UtilizationRecord(1L, 7L, "J. Doe",
                LocalDateTime.of(2026, 3, 2, 6, 0), LocalDateTime.of(2026, 3, 2, 14, 0), 8, 15, 200.0)));
        when(reportStorage.upload(anyString(), org.mockito.ArgumentMatchers.any())).thenReturn("https://s3/report.csv");

        String url = reportService.generateSiteReport(1L);

        ArgumentCaptor<byte[]> content = ArgumentCaptor.forClass(byte[].class);
        verify(reportStorage).upload(anyString(), content.capture());
        String csv = new String(content.getValue(), StandardCharsets.UTF_8);
        assertThat(url).isEqualTo("https://s3/report.csv");
        assertThat(csv).contains("SN-7,NX-336,J. Doe,2026-03-02 06:00:00,2026-03-02 14:00:00,8.0");
    }
}
