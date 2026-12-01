package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.DealCalculation;
import com.scrapmetal.margincalc.domain.DealStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DealCalculationRepository extends JpaRepository<DealCalculation, Long> {

    List<DealCalculation> findAllByOrderByCreatedAtDesc();

    List<DealCalculation> findByStatusOrderByCreatedAtDesc(DealStatus status);
}
