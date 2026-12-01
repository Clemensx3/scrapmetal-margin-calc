package com.scrapmetal.margincalc.bootstrap;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.domain.AppUser;
import com.scrapmetal.margincalc.domain.UserRole;
import com.scrapmetal.margincalc.repository.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("prod")
public class ProdAdminInitializer implements ApplicationRunner {

    private final AppProperties appProperties;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public ProdAdminInitializer(
            AppProperties appProperties,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appProperties = appProperties;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (appUserRepository.count() > 0) {
            return;
        }

        String username = appProperties.admin().username();
        String password = appProperties.admin().password();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Production bootstrap requires non-blank ADMIN_USERNAME and ADMIN_PASSWORD environment variables."
            );
        }

        appUserRepository.save(new AppUser(
                username.trim(),
                passwordEncoder.encode(password),
                UserRole.ADMIN,
                true
        ));
    }
}
