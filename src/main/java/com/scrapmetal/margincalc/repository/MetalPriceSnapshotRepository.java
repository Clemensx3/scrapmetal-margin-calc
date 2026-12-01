package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.MetalPriceSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MetalPriceSnapshotRepository extends JpaRepository<MetalPriceSnapshot, Long> {

    Optional<MetalPriceSnapshot> findTopBySymbolOrderByFetchedAtDesc(String symbol);

    List<MetalPriceSnapshot> findBySymbolOrderByFetchedAtDesc(String symbol);
}
