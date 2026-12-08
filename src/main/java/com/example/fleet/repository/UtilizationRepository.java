package com.example.fleet.repository;

import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.jooq.tables.records.UtilizationRecordRecord;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static com.example.fleet.jooq.Tables.UTILIZATION_RECORD;

@Repository
public class UtilizationRepository {

    private final DSLContext dsl;

    public UtilizationRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public UtilizationRecord insert(UtilizationRecord record) {
        UtilizationRecordRecord saved = dsl.insertInto(UTILIZATION_RECORD)
                .set(UTILIZATION_RECORD.ASSET_ID, record.assetId())
                .set(UTILIZATION_RECORD.OPERATOR_NAME, record.operatorName())
                .set(UTILIZATION_RECORD.STARTED_AT, record.startedAt())
                .set(UTILIZATION_RECORD.ENDED_AT, record.endedAt())
                .set(UTILIZATION_RECORD.ENGINE_HOURS, record.engineHours())
                .set(UTILIZATION_RECORD.IDLE_MINUTES, record.idleMinutes())
                .set(UTILIZATION_RECORD.FUEL_USED_LITERS, record.fuelUsedLiters())
                .returning()
                .fetchOne();
        return toDomain(saved);
    }

    public List<UtilizationRecord> findByAsset(Long assetId) {
        return dsl.selectFrom(UTILIZATION_RECORD)
                .where(UTILIZATION_RECORD.ASSET_ID.eq(assetId))
                .orderBy(UTILIZATION_RECORD.STARTED_AT)
                .fetch(this::toDomain);
    }

    public List<UtilizationRecord> findByAssetBetween(Long assetId, LocalDateTime from, LocalDateTime to) {
        return dsl.selectFrom(UTILIZATION_RECORD)
                .where(UTILIZATION_RECORD.ASSET_ID.eq(assetId))
                .and(UTILIZATION_RECORD.STARTED_AT.ge(from))
                .and(UTILIZATION_RECORD.STARTED_AT.lt(to))
                .orderBy(UTILIZATION_RECORD.STARTED_AT)
                .fetch(this::toDomain);
    }

    private UtilizationRecord toDomain(UtilizationRecordRecord r) {
        return new UtilizationRecord(
                r.getId(),
                r.getAssetId(),
                r.getOperatorName(),
                r.getStartedAt(),
                r.getEndedAt(),
                r.getEngineHours(),
                r.getIdleMinutes(),
                r.getFuelUsedLiters());
    }
}
