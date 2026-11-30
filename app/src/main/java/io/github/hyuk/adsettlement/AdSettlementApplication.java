package io.github.hyuk.adsettlement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan(basePackages = "io.github.hyuk.adsettlement")
public class AdSettlementApplication {
    public static void main(String[] args) {
        SpringApplication.run(AdSettlementApplication.class, args);
    }
}