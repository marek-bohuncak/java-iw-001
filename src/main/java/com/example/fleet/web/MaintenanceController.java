package com.example.fleet.web;

import com.example.fleet.domain.MaintenanceTask;
import com.example.fleet.service.MaintenanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    @Autowired
    private MaintenanceService maintenanceService;

    @GetMapping("/tasks")
    public List<MaintenanceTask> openTasks() {
        return maintenanceService.getOpenTasks();
    }

    @PostMapping("/tasks/{id}/complete")
    public MaintenanceTask complete(@PathVariable Long id) {
        return maintenanceService.completeTask(id);
    }
}
