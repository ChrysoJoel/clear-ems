package com.clearems.controller;

import com.clearems.dto.*;
import com.clearems.service.LeaveService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

  private final LeaveService service;

  public LeaveController(LeaveService service) {
    this.service = service;
  }

  @GetMapping
  public List<LeaveResponse> list() {
    return service.list();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public LeaveResponse create(@Valid @RequestBody LeaveForm request) {
    return service.create(request);
  }

  @PatchMapping("/{id}/decision")
  public LeaveResponse decide(@PathVariable Long id, @Valid @RequestBody LeaveDecision decision) {
    return service.decide(id, decision);
  }
}
