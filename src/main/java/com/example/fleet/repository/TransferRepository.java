package com.example.fleet.repository;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

import static com.example.fleet.jooq.Tables.ASSET_TRANSFER;

@Repository
public class TransferRepository {

    private final DSLContext dsl;

    public TransferRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public void insert(Long assetId, Long fromSiteId, Long toSiteId, String reason) {
        dsl.insertInto(ASSET_TRANSFER)
                .set(ASSET_TRANSFER.ASSET_ID, assetId)
                .set(ASSET_TRANSFER.FROM_SITE_ID, fromSiteId)
                .set(ASSET_TRANSFER.TO_SITE_ID, toSiteId)
                .set(ASSET_TRANSFER.REASON, reason)
                .set(ASSET_TRANSFER.TRANSFERRED_AT, LocalDateTime.now())
                .execute();
    }

    public int countForAsset(Long assetId) {
        return dsl.fetchCount(ASSET_TRANSFER, ASSET_TRANSFER.ASSET_ID.eq(assetId));
    }
}
