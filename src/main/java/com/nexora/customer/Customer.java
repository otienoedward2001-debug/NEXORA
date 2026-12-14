package com.nexora.customer;

import com.nexora.common.Auditable;
import com.nexora.tenant.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "customers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_customers_id_tenant", columnNames = {"id", "tenant_id"})
    },
    indexes = {
        @Index(name = "idx_customers_tenant", columnList = "tenant_id, id"),
        @Index(name = "idx_customers_tenant_email", columnList = "tenant_id, email"),
        @Index(name = "idx_customers_tenant_phone", columnList = "tenant_id, phone")
    })
public class Customer extends Auditable {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "tenant_id", nullable = false, insertable = false, updatable = false)
    private Long tenantId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tenant_id", insertable = false, updatable = false)
    private Tenant tenant;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "loyalty_points", nullable = false)
    private Integer loyaltyPoints = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Integer getLoyaltyPoints() { return loyaltyPoints; }
    public void setLoyaltyPoints(Integer loyaltyPoints) { this.loyaltyPoints = loyaltyPoints; }
}