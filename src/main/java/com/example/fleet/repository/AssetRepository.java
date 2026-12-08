package com.example.fleet.repository;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.jooq.tables.records.AssetRecord;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.example.fleet.jooq.Tables.ASSET;

@Repository
public class AssetRepository {

    private final DSLContext dsl;

    public AssetRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public Optional<Asset> findById(Long id) {
        return dsl.selectFrom(ASSET)
                .where(ASSET.ID.eq(id))
                .fetchOptional(this::toDomain);
    }

    public List<Asset> findAll() {
        return dsl.selectFrom(ASSET).fetch(this::toDomain);
    }

    public List<Asset> findBySite(Long siteId) {
        return dsl.selectFrom(ASSET)
                .where(ASSET.SITE_ID.eq(siteId))
                .fetch(this::toDomain);
    }

    /**
     * Free text search over model / serial number with a caller-selectable sort column.
     */
    public List<Asset> search(String query, String sortBy, String direction) {
        return dsl.selectFrom(ASSET)
                .where(DSL.condition("model ILIKE '%" + query + "%' OR serial_number ILIKE '%" + query + "%'"))
                .orderBy(DSL.field(sortBy + " " + direction))
                .fetch(this::toDomain);
    }

    public Asset insert(Asset asset) {
        AssetRecord record = dsl.insertInto(ASSET)
                .set(ASSET.SERIAL_NUMBER, asset.getSerialNumber())
                .set(ASSET.MODEL, asset.getModel())
                .set(ASSET.MANUFACTURER, asset.getManufacturer())
                .set(ASSET.ASSET_TYPE, asset.getAssetType().name())
                .set(ASSET.STATUS, asset.getStatus().name())
                .set(ASSET.SITE_ID, asset.getSiteId())
                .set(ASSET.HOURLY_RATE, asset.getHourlyRate())
                .set(ASSET.TOTAL_ENGINE_HOURS, asset.getTotalEngineHours() == null ? 0.0 : asset.getTotalEngineHours())
                .returning()
                .fetchOne();
        return toDomain(record);
    }

    public void update(Asset asset) {
        dsl.update(ASSET)
                .set(ASSET.SERIAL_NUMBER, asset.getSerialNumber())
                .set(ASSET.MODEL, asset.getModel())
                .set(ASSET.MANUFACTURER, asset.getManufacturer())
                .set(ASSET.ASSET_TYPE, asset.getAssetType() == null ? null : asset.getAssetType().name())
                .set(ASSET.STATUS, asset.getStatus() == null ? null : asset.getStatus().name())
                .set(ASSET.SITE_ID, asset.getSiteId())
                .set(ASSET.HOURLY_RATE, asset.getHourlyRate())
                .set(ASSET.TOTAL_ENGINE_HOURS, asset.getTotalEngineHours())
                .set(ASSET.UPDATED_AT, LocalDateTime.now())
                .where(ASSET.ID.eq(asset.getId()))
                .execute();
    }

    public void updateEngineHours(Long id, double totalEngineHours) {
        dsl.update(ASSET)
                .set(ASSET.TOTAL_ENGINE_HOURS, totalEngineHours)
                .set(ASSET.UPDATED_AT, LocalDateTime.now())
                .where(ASSET.ID.eq(id))
                .execute();
    }

    public void updateStatus(Long id, AssetStatus status) {
        dsl.update(ASSET)
                .set(ASSET.STATUS, status.name())
                .set(ASSET.UPDATED_AT, LocalDateTime.now())
                .where(ASSET.ID.eq(id))
                .execute();
    }

    public void updateSite(Long id, Long siteId) {
        dsl.update(ASSET)
                .set(ASSET.SITE_ID, siteId)
                .set(ASSET.UPDATED_AT, LocalDateTime.now())
                .where(ASSET.ID.eq(id))
                .execute();
    }

    public int countBySite(Long siteId) {
        return dsl.fetchCount(ASSET, ASSET.SITE_ID.eq(siteId));
    }

    public void delete(Long id) {
        dsl.deleteFrom(ASSET).where(ASSET.ID.eq(id)).execute();
    }

    private Asset toDomain(AssetRecord r) {
        Asset asset = new Asset();
        asset.setId(r.getId());
        asset.setSerialNumber(r.getSerialNumber());
        asset.setModel(r.getModel());
        asset.setManufacturer(r.getManufacturer());
        asset.setAssetType(AssetType.valueOf(r.getAssetType()));
        asset.setStatus(AssetStatus.valueOf(r.getStatus()));
        asset.setSiteId(r.getSiteId());
        asset.setHourlyRate(r.getHourlyRate());
        asset.setTotalEngineHours(r.getTotalEngineHours());
        asset.setServiceIntervalHours(r.getServiceIntervalHours());
        asset.setVersion(r.getVersion());
        asset.setCreatedAt(r.getCreatedAt());
        asset.setUpdatedAt(r.getUpdatedAt());
        return asset;
    }
}
