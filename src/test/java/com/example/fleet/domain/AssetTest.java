package com.example.fleet.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssetTest {

    @Test
    void assetsWithSameSerialNumberAreEqual() {
        Asset a = asset(1L, "SN-0001");
        Asset b = asset(2L, "SN-0001");

        assertThat(a).isEqualTo(b);
    }

    @Test
    void assetsWithDifferentSerialNumberAreNotEqual() {
        assertThat(asset(1L, "SN-0001")).isNotEqualTo(asset(1L, "SN-0002"));
    }

    @Test
    void toStringContainsSerialNumber() {
        assertThat(asset(1L, "SN-0001").toString()).contains("SN-0001");
    }

    private static Asset asset(Long id, String serial) {
        Asset asset = new Asset();
        asset.setId(id);
        asset.setSerialNumber(serial);
        asset.setModel("NX-336");
        return asset;
    }
}
