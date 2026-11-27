package com.brayanmonteiro.starter.bootstrap;

import com.brayanmonteiro.starter.application.admin.SeedService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Roda seed básico + demos no boot quando {@code app.seed.enabled=true}.
 * Para re-seed sem rebuild: {@code ./bin/seed} (endpoint admin).
 */
@Component
public class DataSeeder implements ApplicationRunner {
    private final SeedService seedService;

    public DataSeeder(SeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedService.isEnabled()) {
            return;
        }
        seedService.seedBasics();
        seedService.seedDemoUsersToDefault();
    }
}
