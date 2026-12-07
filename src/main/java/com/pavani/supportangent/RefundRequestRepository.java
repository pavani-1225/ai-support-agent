package com.pavani.supportangent;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {

    boolean existsByOrderIdAndStatus(Long orderId, String status);
}
