package com.bnp.trs.repair;

import java.util.*;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairRepository extends JpaRepository<RepairEntity, UUID> {
  @EntityGraph(attributePaths = "transaction")
  Optional<RepairEntity> findByTransaction_Id(UUID transactionId);

  @Override
  @EntityGraph(attributePaths = "transaction")
  Optional<RepairEntity> findById(UUID id);

  @Override
  @EntityGraph(attributePaths = "transaction")
  org.springframework.data.domain.Page<RepairEntity> findAll(
      org.springframework.data.domain.Pageable pageable);
}
