package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.TollRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TollRuleRepository extends JpaRepository<TollRule, Long> {

    Optional<TollRule> findByOriginCountryAndDestinationCountry(CountryCode originCountry, CountryCode destinationCountry);

    List<TollRule> findAllByOrderByOriginCountryAscDestinationCountryAsc();
}
