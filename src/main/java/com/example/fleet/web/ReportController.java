package com.example.fleet.web;

import com.example.fleet.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @PostMapping("/sites/{siteId}")
    public Map<String, String> generateSiteReport(@PathVariable Long siteId) {
        return Map.of("url", reportService.generateSiteReport(siteId));
    }
}
