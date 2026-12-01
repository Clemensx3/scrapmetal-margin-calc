package com.scrapmetal.margincalc.bootstrap;

import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.AppUser;
import com.scrapmetal.margincalc.domain.UserRole;
import com.scrapmetal.margincalc.repository.AppUserRepository;
import com.scrapmetal.margincalc.repository.BuyerPriceRepository;
import com.scrapmetal.margincalc.repository.BuyerRepository;
import com.scrapmetal.margincalc.repository.DealCalculationRepository;
import com.scrapmetal.margincalc.repository.MetalPriceSnapshotRepository;
import com.scrapmetal.margincalc.repository.MetalTypeRepository;
import com.scrapmetal.margincalc.repository.TollRuleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "app.admin.username=prod_admin",
        "app.admin.password=SuperSecretProd!2026"
})
@ActiveProfiles("prod")
class ProdProfileBootstrapTests {

    @Autowired
    private ProdAdminInitializer prodAdminInitializer;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BuyerRepository buyerRepository;

    @Autowired
    private MetalTypeRepository metalTypeRepository;

    @Autowired
    private BuyerPriceRepository buyerPriceRepository;

    @Autowired
    private MetalPriceSnapshotRepository metalPriceSnapshotRepository;

    @Autowired
    private TollRuleRepository tollRuleRepository;

    @Autowired
    private DealCalculationRepository dealCalculationRepository;

    @Test
    void bootstrapsOnlyInitialAdminUserAndLeavesBusinessTablesEmpty() {
        AppUser admin = appUserRepository.findByUsername("prod_admin").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.isEnabled()).isTrue();
        assertThat(admin.getPasswordHash()).isNotEqualTo("SuperSecretProd!2026");
        assertThat(admin.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("SuperSecretProd!2026", admin.getPasswordHash())).isTrue();

        assertThat(appUserRepository.findByUsername("demo")).isEmpty();
        assertThat(appUserRepository.count()).isEqualTo(1);

        assertThat(buyerRepository.count()).isZero();
        assertThat(metalTypeRepository.count()).isZero();
        assertThat(buyerPriceRepository.count()).isZero();
        assertThat(metalPriceSnapshotRepository.count()).isZero();
        assertThat(tollRuleRepository.count()).isZero();
        assertThat(dealCalculationRepository.count()).isZero();
    }

    @Test
    void prodAdminInitializerIsIdempotent() {
        prodAdminInitializer.run(new DefaultApplicationArguments());
        assertThat(appUserRepository.count()).isEqualTo(1);
    }
}
