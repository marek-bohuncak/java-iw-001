package com.example.fleet.web;

import com.example.fleet.domain.FleetSummary;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.domain.UtilizationSummary;
import com.example.fleet.service.UtilizationService;
import com.example.fleet.web.dto.UtilizationRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
public class UtilizationController {

    @Autowired
    private UtilizationService utilizationService;

    @PostMapping("/api/assets/{id}/utilization")
    @ResponseStatus(HttpStatus.CREATED)
    public UtilizationRecord record(@PathVariable Long id, @Valid @RequestBody UtilizationRequest request) {
        return utilizationService.recordUtilization(id, request);
    }

    @PostMapping("/api/assets/{id}/utilization/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<UtilizationRecord> recordBatch(@PathVariable Long id, @Valid @RequestBody List<UtilizationRequest> requests) {
        return utilizationService.importBatch(id, requests);
    }

    @GetMapping("/api/assets/{id}/utilization/summary")
    public UtilizationSummary summary(@PathVariable Long id,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return utilizationService.getSummary(id, from, to);
    }

    @GetMapping("/api/fleet/summary")
    public FleetSummary fleetSummary() {
        return utilizationService.getFleetSummary();
    }
}
