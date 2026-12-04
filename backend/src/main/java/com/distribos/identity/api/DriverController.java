package com.distribos.identity.api;

import com.distribos.identity.api.IdentityPayloads.DriverResponse;
import com.distribos.identity.application.UserAdminService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/drivers")
public class DriverController {

  private final UserAdminService users;

  public DriverController(UserAdminService users) {
    this.users = users;
  }

  @GetMapping
  public List<DriverResponse> list() {
    return users.listDrivers();
  }
}
