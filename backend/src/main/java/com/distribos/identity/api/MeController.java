package com.distribos.identity.api;

import com.distribos.identity.api.IdentityPayloads.ActiveCompanyRequest;
import com.distribos.identity.api.IdentityPayloads.MeResponse;
import com.distribos.identity.api.IdentityPayloads.PermissionsResponse;
import com.distribos.identity.application.MeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

  private final MeService me;

  public MeController(MeService me) {
    this.me = me;
  }

  @GetMapping
  public MeResponse current() {
    return me.current();
  }

  @GetMapping("/permissions")
  public PermissionsResponse permissions() {
    return me.permissions();
  }

  @PostMapping("/active-company")
  public MeResponse activate(@Valid @RequestBody ActiveCompanyRequest request) {
    return me.activate(request);
  }
}
