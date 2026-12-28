package org.faizan.test.mcpserver.repository;

import org.faizan.test.mcpserver.domain.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, Long> {
}
