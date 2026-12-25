package io.github.hyuk.adsettlement.billing.support;

import io.github.hyuk.adsettlement.billing.business.BillingExecutor;
import io.github.hyuk.adsettlement.billing.business.BillingQueryService;
import io.github.hyuk.adsettlement.billing.business.BillingService;
import io.github.hyuk.adsettlement.billing.business.BillingTaskService;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import io.github.hyuk.adsettlement.billing.implement.BillingAppender;
import io.github.hyuk.adsettlement.billing.implement.BillingReader;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskAppender;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskReader;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskUpdater;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationAppender;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationReader;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationUpdater;
import io.github.hyuk.adsettlement.billing.persistence.Billing;
import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import org.mockito.Mockito;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackageClasses = Billing.class)
@EnableJpaRepositories(basePackageClasses = BillingRepository.class)
@EnableConfigurationProperties(BillingProperties.class)
@Import({
        BillingService.class,
        BillingQueryService.class,
        BillingAppender.class,
        BillingReader.class,
        CpaReservationAppender.class,
        CpaReservationReader.class,
        CpaReservationUpdater.class,
        BillingTaskService.class,
        BillingExecutor.class,
        BillingTaskAppender.class,
        BillingTaskReader.class,
        BillingTaskUpdater.class
})
public class BillingTestApplicationConfig {

    @Bean
    AdImpressionQueryPort adImpressionQueryPort() {
        return Mockito.mock(AdImpressionQueryPort.class);
    }

    @Bean
    AdSelectionQueryPort adSelectionQueryPort() {
        return Mockito.mock(AdSelectionQueryPort.class);
    }

    @Bean
    AdvertisementQueryPort advertisementQueryPort() {
        return Mockito.mock(AdvertisementQueryPort.class);
    }
}