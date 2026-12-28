package com.clearems.controller;

import com.clearems.dto.DashboardResponse;
import com.clearems.service.DashboardService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

  private final DashboardService service;

  public DashboardController(DashboardService service) {
    this.service = service;
  }

  @GetMapping
  public DashboardResponse statistics() {
    return service.statistics();
  }
}
