package com.distribos.organization.infrastructure;

import com.distribos.shared.persistence.TimestampedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "companies")
public class CompanyEntity extends TimestampedEntity {

  @Id
  private UUID id;

  @Column(name = "trade_name", nullable = false, length = 160)
  private String tradeName;

  @Column(name = "legal_name", nullable = false, length = 160)
  private String legalName;

  @Column(length = 240)
  private String address;

  @Column(length = 40)
  private String phone;

  @Column(length = 160)
  private String email;

  @Column(name = "country_code", nullable = false, length = 2)
  private String countryCode;

  @Column(name = "currency_code", nullable = false, length = 3)
  private String currencyCode;

  @Column(name = "time_zone", nullable = false, length = 64)
  private String timeZone;

  protected CompanyEntity() {
  }

  public static CompanyEntity create(
      String tradeName,
      String legalName,
      String address,
      String phone,
      String email) {
    CompanyEntity company = new CompanyEntity();
    company.id = UUID.randomUUID();
    company.tradeName = tradeName;
    company.legalName = legalName;
    company.address = address;
    company.phone = phone;
    company.email = email;
    company.countryCode = "SN";
    company.currencyCode = "XOF";
    company.timeZone = "Africa/Dakar";
    return company;
  }

  public void update(
      String tradeName,
      String legalName,
      String address,
      String phone,
      String email,
      String countryCode,
      String currencyCode,
      String timeZone) {
    this.tradeName = tradeName;
    this.legalName = legalName;
    this.address = address;
    this.phone = phone;
    this.email = email;
    this.countryCode = countryCode;
    this.currencyCode = currencyCode;
    this.timeZone = timeZone;
  }

  public UUID getId() {
    return id;
  }

  public String getTradeName() {
    return tradeName;
  }

  public String getLegalName() {
    return legalName;
  }

  public String getAddress() {
    return address;
  }

  public String getPhone() {
    return phone;
  }

  public String getEmail() {
    return email;
  }

  public String getCountryCode() {
    return countryCode;
  }

  public String getCurrencyCode() {
    return currencyCode;
  }

  public String getTimeZone() {
    return timeZone;
  }
}
