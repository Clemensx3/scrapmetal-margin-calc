package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.BuyerPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuyerPriceRepository extends JpaRepository<BuyerPrice, Long> {

    Optional<BuyerPrice> findByBuyerIdAndMetalTypeId(Long buyerId, Long metalTypeId);

    List<BuyerPrice> findByBuyerId(Long buyerId);

    List<BuyerPrice> findByMetalTypeId(Long metalTypeId);
}
