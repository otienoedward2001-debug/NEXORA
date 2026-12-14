package com.nexora.sales;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {
    List<SaleItem> findByTenantId(Long tenantId);
    List<SaleItem> findByTenantIdAndSaleId(Long tenantId, Long saleId);
}