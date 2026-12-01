package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.GlobalSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GlobalSettingsRepository extends JpaRepository<GlobalSettings, Long> {
}
