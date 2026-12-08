package com.example.fleet.repository;

import com.example.fleet.domain.MaintenanceTask;
import com.example.fleet.domain.MaintenanceType;
import com.example.fleet.jooq.tables.records.MaintenanceTaskRecord;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.example.fleet.jooq.Tables.MAINTENANCE_TASK;

@Repository
public class MaintenanceRepository {

    private final DSLContext dsl;

    public MaintenanceRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public MaintenanceTask insert(Long assetId, MaintenanceType type, double dueAtHours) {
        MaintenanceTaskRecord record = dsl.insertInto(MAINTENANCE_TASK)
                .set(MAINTENANCE_TASK.ASSET_ID, assetId)
                .set(MAINTENANCE_TASK.TASK_TYPE, type.ordinal())
                .set(MAINTENANCE_TASK.DUE_AT_HOURS, dueAtHours)
                .set(MAINTENANCE_TASK.STATUS, MaintenanceTask.OPEN)
                .returning()
                .fetchOne();
        return toDomain(record);
    }

    public Optional<MaintenanceTask> findById(Long id) {
        return dsl.selectFrom(MAINTENANCE_TASK)
                .where(MAINTENANCE_TASK.ID.eq(id))
                .fetchOptional(this::toDomain);
    }

    public List<MaintenanceTask> findOpen() {
        return dsl.selectFrom(MAINTENANCE_TASK)
                .where(MAINTENANCE_TASK.STATUS.eq(MaintenanceTask.OPEN))
                .orderBy(MAINTENANCE_TASK.CREATED_AT)
                .fetch(this::toDomain);
    }

    public List<MaintenanceTask> findByStatus(String status) {
        return dsl.selectFrom(MAINTENANCE_TASK)
                .where(DSL.condition("status = '" + status + "'"))
                .orderBy(MAINTENANCE_TASK.CREATED_AT)
                .fetch(this::toDomain);
    }

    public void markCompleted(Long id) {
        dsl.update(MAINTENANCE_TASK)
                .set(MAINTENANCE_TASK.STATUS, MaintenanceTask.DONE)
                .set(MAINTENANCE_TASK.COMPLETED_AT, LocalDateTime.now())
                .where(MAINTENANCE_TASK.ID.eq(id))
                .execute();
    }

    private MaintenanceTask toDomain(MaintenanceTaskRecord r) {
        return new MaintenanceTask(
                r.getId(),
                r.getAssetId(),
                MaintenanceType.values()[r.getTaskType()],
                r.getDueAtHours(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getCompletedAt());
    }
}
