package com.tenantflow.repository;

import com.tenantflow.domain.OrderReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderReportRepository extends JpaRepository<OrderReport, String> {
  @Query("""
      select o from OrderReport o
      where o.tenant.code = :tenantId
        and (:status = 'ALL' or o.status = :status)
        and (:keyword = '' or lower(o.orderNo) like lower(concat('%', :keyword, '%'))
          or lower(o.customerName) like lower(concat('%', :keyword, '%')))
      order by o.updatedAt desc
      """)
  Page<OrderReport> search(String tenantId, String keyword, String status, Pageable pageable);
}
