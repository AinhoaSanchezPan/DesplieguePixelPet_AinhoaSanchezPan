package com.tfg.pixelpet.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionTiempo {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
