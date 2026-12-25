package io.github.hyuk.adsettlement.bidding.support;

import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackageClasses = AdSelection.class)
@EnableJpaRepositories(basePackageClasses = AdSelectionRepository.class)
public class BiddingTestApplicationConfig {
}
