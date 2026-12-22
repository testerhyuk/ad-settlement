package io.github.hyuk.adsettlement.adevent.support;

import io.github.hyuk.adsettlement.adevent.business.AdClickService;
import io.github.hyuk.adsettlement.adevent.business.AdConversionService;
import io.github.hyuk.adsettlement.adevent.business.AdHideQueryService;
import io.github.hyuk.adsettlement.adevent.business.AdHideService;
import io.github.hyuk.adsettlement.adevent.business.AdImpressionService;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.business.properties.AdHideProperties;
import io.github.hyuk.adsettlement.adevent.implement.*;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpressionRepository;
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
@EntityScan(basePackageClasses = AdImpression.class)
@EnableJpaRepositories(basePackageClasses = AdImpressionRepository.class)
@EnableConfigurationProperties(AdHideProperties.class)
@Import({
        AdImpressionService.class,
        AdImpressionAppender.class,
        AdImpressionReader.class,

        AdClickService.class,
        AdClickAppender.class,
        AdClickReader.class,

        AdConversionService.class,
        AdConversionAppender.class,
        AdConversionReader.class,
        AdConversionValidator.class,

        AdHideService.class,
        AdHideQueryService.class,
        AdHideAppender.class,
        AdHideReader.class,
        AdHideValidator.class,

        ImpressionEventRecorder.class,
        ConversionEventRecorder.class
})
public class AdEventTestApplicationConfig {
    @Bean
    AdSelectionQueryPort adSelectionQueryPort() {
        return Mockito.mock(AdSelectionQueryPort.class);
    }

    @Bean
    AdvertisementQueryPort advertisementQueryPort() {
        return Mockito.mock(AdvertisementQueryPort.class);
    }
}
