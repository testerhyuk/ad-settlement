package io.github.hyuk.adsettlement.advertising.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * PURCHASE 광고의 노출 1건당 최대 전환 과금 횟수
 * - 과금 기준(billing)과 광고 후보 최소 예산 기준이 같은 값을 쓰도록 billing 설정값을 함께 참조한다
 */
@ConfigurationProperties(prefix = "billing.conversion")
public record PurchaseConversionLimitProperties(
        Integer purchaseMaxBillingCount
) {
}
