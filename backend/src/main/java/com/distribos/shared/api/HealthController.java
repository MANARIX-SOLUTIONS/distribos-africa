package com.distribos.shared.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "platform")
public class HealthController {

  @GetMapping("/health")
  @Operation(summary = "Santé applicative du socle")
  public Map<String, String> health() {
    return Map.of(
        "status", "UP",
        "service", "distribos-africa");
  }
}
