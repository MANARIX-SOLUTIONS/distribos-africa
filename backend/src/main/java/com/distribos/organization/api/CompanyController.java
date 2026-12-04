package com.distribos.organization.api;

import com.distribos.organization.api.OrganizationPayloads.CompanyResponse;
import com.distribos.organization.api.OrganizationPayloads.UpdateCompanyRequest;
import com.distribos.organization.application.CompanyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/company")
public class CompanyController {

  private final CompanyService companies;

  public CompanyController(CompanyService companies) {
    this.companies = companies;
  }

  @GetMapping
  public CompanyResponse current() {
    return companies.current();
  }

  @PatchMapping
  public CompanyResponse update(@Valid @RequestBody UpdateCompanyRequest request) {
    return companies.update(request);
  }
}
