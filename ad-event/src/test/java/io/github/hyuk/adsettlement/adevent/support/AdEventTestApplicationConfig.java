package io.github.hyuk.adsettlement.adevent.support;

import io.github.hyuk.adsettlement.adevent.business.AdClickService;
import io.github.hyuk.adsettlement.adevent.business.AdImpressionService;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.implement.AdClickAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpressionRepository;
import org.mockito.Mockito;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackageClasses = AdImpression.class)
@EnableJpaRepositories(basePackageClasses = AdImpressionRepository.class)
@Import({
        AdImpressionService.class,
        AdImpressionAppender.class,
        AdImpressionReader.class,
        AdClickService.class,
        AdClickAppender.class,
        AdClickReader.class
})
public class AdEventTestApplicationConfig {

    @Bean
    AdSelectionQueryPort adSelectionQueryPort() {
        return Mockito.mock(AdSelectionQueryPort.class);
    }
}