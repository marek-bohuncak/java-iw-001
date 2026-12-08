package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.domain.Site;
import com.example.fleet.exception.AssetTransferException;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.TransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssetServiceTest {

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private SiteCache siteCache;

    @InjectMocks
    private AssetService assetService;

    @Test
    void createAssetDefaultsStatusToActive() {
        Asset asset = asset("SN-1");
        when(assetRepository.insert(any())).thenAnswer(inv -> inv.getArgument(0));

        Asset created = assetService.createAsset(asset);

        assertThat(created.getStatus()).isEqualTo(AssetStatus.ACTIVE);
        verify(assetRepository).insert(asset);
    }

    @Test
    void bulkImportCreatesEveryAsset() {
        when(assetRepository.insert(any())).thenAnswer(inv -> inv.getArgument(0));

        List<Asset> created = assetService.bulkImport(List.of(asset("SN-1"), asset("SN-2")));

        assertThat(created).hasSize(2);
        verify(assetRepository, times(2)).insert(any());
    }

    @Test
    void transferMovesAssetAndWritesAuditRecord() throws Exception {
        Asset asset = asset("SN-1");
        asset.setId(10L);
        asset.setSiteId(1L);
        when(assetRepository.findById(10L)).thenReturn(Optional.of(asset));
        when(siteCache.get(2L)).thenReturn(site(2L, 40));
        when(assetRepository.countBySite(2L)).thenReturn(5);

        Asset moved = assetService.transferAsset(10L, 2L, "Project start");

        assertThat(moved.getSiteId()).isEqualTo(2L);
        verify(assetRepository).updateSite(10L, 2L);
        verify(transferRepository).insert(10L, 1L, 2L, "Project start");
    }

    @Test
    void transferFailsWhenSiteIsFull() {
        Asset asset = asset("SN-1");
        asset.setId(10L);
        when(assetRepository.findById(10L)).thenReturn(Optional.of(asset));
        when(siteCache.get(3L)).thenReturn(site(3L, 2));
        when(assetRepository.countBySite(3L)).thenReturn(3);

        assertThatThrownBy(() -> assetService.transferAsset(10L, 3L, "Overflow"))
                .isInstanceOf(AssetTransferException.class);
        verify(transferRepository, never()).insert(anyLong(), any(), eq(3L), any());
    }

    private static Asset asset(String serial) {
        Asset asset = new Asset();
        asset.setSerialNumber(serial);
        asset.setModel("NX-336");
        asset.setManufacturer("Northfield Machinery");
        asset.setAssetType(AssetType.EXCAVATOR);
        return asset;
    }

    private static Site site(Long id, int maxAssets) {
        Site site = new Site();
        site.setId(id);
        site.setName("Site " + id);
        site.setMaxAssets(maxAssets);
        return site;
    }
}
