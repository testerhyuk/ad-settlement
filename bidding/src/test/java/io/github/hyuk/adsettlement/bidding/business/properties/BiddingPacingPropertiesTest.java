package io.github.hyuk.adsettlement.bidding.business.properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("예산 페이싱 설정 테스트")
class BiddingPacingPropertiesTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 23, 25})
    @DisplayName("시간별 비중이 24개가 아니면 예외가 발생한다")
    void invalidHourlyWeights(int count) {
        assertThatThrownBy(() -> create(count)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("시간별 비중이 24개면 만들어진다")
    void validHourlyWeights() {
        assertThatCode(() -> create(24)).doesNotThrowAnyException();
    }

    private BiddingPacingProperties create(int hourlyWeightCount) {
        return new BiddingPacingProperties(
                ZoneId.of("Asia/Seoul"),
                new BigDecimal("2"),
                new BigDecimal("30.4"),
                new BigDecimal("0.9"),
                Collections.nCopies(hourlyWeightCount, BigDecimal.ONE)
        );
    }
}
