package com.nexora.tenant;

import com.nexora.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "tenants",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_tenants_id_tenant", columnNames = {"id", "id"}),
        @UniqueConstraint(name = "uk_tenants_subdomain", columnNames = "subdomain")
    },
    indexes = {
        @Index(name = "idx_tenants_status", columnList = "status")
    })
public class Tenant extends Auditable {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "business_name", nullable = false)
    private String businessName;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Column(name = "subdomain", nullable = false, length = 100, unique = true)
    private String subdomain;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode = "KE";

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "KES";

    @Column(name = "time_zone", nullable = false, length = 64)
    private String timeZone = "Africa/Nairobi";

    @Column(name = "default_tax_rate", nullable = false, precision = 19, scale = 4)
    private BigDecimal defaultTaxRate = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "active";

    // Getters and setters
    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getSubdomain() { return subdomain; }
    public void setSubdomain(String subdomain) { this.subdomain = subdomain; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public String getTimeZone() { return timeZone; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }

    public BigDecimal getDefaultTaxRate() { return defaultTaxRate; }
    public void setDefaultTaxRate(BigDecimal defaultTaxRate) { this.defaultTaxRate = defaultTaxRate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}