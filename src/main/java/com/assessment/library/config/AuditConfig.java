package com.assessment.library.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class AuditConfig {

    /**
     * Provides the current actor for @CreatedBy / @LastModifiedBy.
     *
     * Replace the "system" literal with your actual authentication source
     * when security is added (e.g. SecurityContextHolder.getContext()
     * .getAuthentication().getName()).
     */
    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> Optional.of("system");
    }
}
