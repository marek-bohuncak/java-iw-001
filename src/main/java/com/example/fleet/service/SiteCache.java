package com.example.fleet.service;

import com.example.fleet.domain.Site;
import com.example.fleet.repository.SiteRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Sites rarely change, so we keep them in memory and refresh periodically instead of hitting the DB.
 */
@Component
public class SiteCache {

    private final Map<Long, Site> sites = new HashMap<>();

    @Autowired
    private SiteRepository siteRepository;

    @PostConstruct
    public void init() {
        refresh();
    }

    @Scheduled(fixedRateString = "${fleet.site-cache.refresh-ms}")
    public void refresh() {
        sites.clear();
        for (Site site : siteRepository.findAll()) {
            sites.put(site.getId(), site);
        }
    }

    public Site get(Long id) {
        return sites.get(id);
    }

    public Collection<Site> all() {
        return sites.values();
    }
}
