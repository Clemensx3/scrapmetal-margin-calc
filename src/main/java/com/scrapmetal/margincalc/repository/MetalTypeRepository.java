package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.MetalType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MetalTypeRepository extends JpaRepository<MetalType, Long> {

    Optional<MetalType> findByCode(String code);

    List<MetalType> findByActiveTrueOrderByNameAsc();
}
