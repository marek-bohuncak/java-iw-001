package com.example.fleet.repository;

import com.example.fleet.domain.Site;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class SiteRepository {

    private final DSLContext dsl;

    public SiteRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public List<Site> findAll() {
        return dsl.select()
                .from(table("site"))
                .fetch(this::toDomain);
    }

    public Optional<Site> findById(Long id) {
        return dsl.select()
                .from(table("site"))
                .where(field("id").eq(id))
                .fetchOptional(this::toDomain);
    }

    private Site toDomain(Record r) {
        Site site = new Site();
        site.setId(r.get("id", Long.class));
        site.setName(r.get("name", String.class));
        site.setRegion(r.get("region", String.class));
        site.setTimezone(r.get("timezone", String.class));
        site.setMaxAssets(r.get("max_assets", Integer.class));
        return site;
    }
}
