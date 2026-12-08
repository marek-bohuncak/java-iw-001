package com.example.fleet.it;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.repository.AssetRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JooqTest
@Testcontainers
@Import(AssetRepository.class)
class AssetRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private AssetRepository assetRepository;

    @MockitoBean
    private CacheManager cacheManager;

    @Test
    void insertsAndFindsAsset() {
        Asset saved = assetRepository.insert(asset("RX-100", "RX-990"));

        assertThat(assetRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void searchMatchesModelAndSortsBySelectedColumn() {
        assetRepository.insert(asset("B-200", "LX-210"));
        assetRepository.insert(asset("A-100", "LX-210"));

        List<Asset> result = assetRepository.search("LX", "serial_number", "asc");

        assertThat(result).extracting(Asset::getSerialNumber).containsExactly("A-100", "B-200");
    }

    @Test
    void countsAssetsOnSite() {
        Asset a = asset("C-300", "LX-210");
        a.setSiteId(2L);
        assetRepository.insert(a);

        assertThat(assetRepository.countBySite(2L)).isEqualTo(1);
    }

    private static Asset asset(String serial, String model) {
        Asset asset = new Asset();
        asset.setSerialNumber(serial);
        asset.setModel(model);
        asset.setManufacturer("Northfield Machinery");
        asset.setAssetType(AssetType.EXCAVATOR);
        asset.setStatus(AssetStatus.ACTIVE);
        return asset;
    }
}
