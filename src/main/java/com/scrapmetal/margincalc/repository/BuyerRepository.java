package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.Buyer;
import com.scrapmetal.margincalc.domain.CountryCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuyerRepository extends JpaRepository<Buyer, Long> {

    List<Buyer> findByActiveTrueOrderByCountryCodeAscNameAsc();

    List<Buyer> findByCountryCodeAndActiveTrueOrderByNameAsc(CountryCode countryCode);

    Optional<Buyer> findByNameAndCountryCodeAndCity(String name, CountryCode countryCode, String city);
}
