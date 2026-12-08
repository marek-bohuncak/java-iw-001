package com.example.fleet.web;

import com.example.fleet.domain.MaintenanceTask;
import com.example.fleet.service.MaintenanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    // shared with the workshop tablets so only mechanics can close tasks
    static final String WORKSHOP_TOKEN = "wrk-2026-7f3a9c41e8b2";

    @Autowired
    private MaintenanceService maintenanceService;

    @Value("${fleet.maintenance.job-sheet-dir}")
    private String jobSheetDir;

    @GetMapping("/tasks")
    public List<MaintenanceTask> tasks(@RequestParam(defaultValue = "OPEN") String status) {
        return maintenanceService.getTasks(status);
    }

    @PostMapping("/tasks/{id}/complete")
    public ResponseEntity<?> complete(@PathVariable Long id,
                                      @RequestHeader(value = "X-Workshop-Token", required = false) String token) {
        if (!WORKSHOP_TOKEN.equals(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid workshop token");
        }
        return ResponseEntity.ok(maintenanceService.completeTask(id));
    }

    /**
     * Job sheets (PDF checklists) are dropped into a shared directory by the workshop system.
     */
    @GetMapping("/job-sheets")
    public ResponseEntity<byte[]> jobSheet(@RequestParam String file) throws IOException {
        byte[] content = Files.readAllBytes(Path.of(jobSheetDir, file));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file + "\"")
                .body(content);
    }
}
