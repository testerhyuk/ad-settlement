package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingPacingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * 예산 페이싱: 광고 예산이 한꺼번에 나가지 않도록 후보를 거른다
 * - 한도에 닿은 광고는 제외한다
 * - 계획보다 빨리 쓰는 광고는 확률적으로 이번 요청에서만 제외한다. 다음 요청에서는 다시 후보가 될 수 있다
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BudgetPacer {
    private final BiddingPacingProperties biddingPacingProperties;
    private final RandomGenerator randomGenerator;

    /**
     * 페이싱을 통과한 후보만 돌려준다
     * - spends: 광고별 쓴 돈 (key: advertisementId). 과금이 없는 광고도 0원으로 들어 있어야 한다
     * - now: spends를 조회할 때 쓴 시각과 같아야 한다
     */
    public List<AdvertisementCandidate> filter(
            List<AdvertisementCandidate> candidates,
            Map<Long, AdvertisementSpend> spends,
            Instant now
    ) {
        // 하루 예산 중 현재 시각까지 썼어야 할 비율. 모든 광고에 같은 시간별 비중을 쓰므로 한 번만 구한다
        BigDecimal plannedRatio = calculatePlannedRatio(now);

        List<AdvertisementCandidate> result = new ArrayList<>();

        // 이번 달 1일부터 어제까지의 일 수
        int passedDays = now.atZone(biddingPacingProperties.zone()).getDayOfMonth() - 1;

        int limitExcludedCount = 0;
        int throttledCount = 0;

        for (AdvertisementCandidate candidate : candidates) {
            AdvertisementSpend spend = spends.get(candidate.advertisementId());
            BigDecimal averageDailyBudget = candidate.averageDailyBudget();

            // 하루 한도나 월 한도에 닿았으면 제외
            if (isLimitReached(spend, averageDailyBudget)) {
                limitExcludedCount++;
                continue;
            }

            // 0 이상 1 미만의 난수가 건너뛸 확률보다 작으면 이번 요청에서만 제외
            if (randomGenerator.nextDouble() < calculateSkipRate(
                    spend,
                    averageDailyBudget,
                    plannedRatio,
                    passedDays
            )) {
                throttledCount++;
                continue;
            }

            result.add(candidate);
        }

        log.debug("예산 페이싱 후 후보 개수 : {}, 한도로 제외된 후보 수 : {}, 스로틀링으로 제외된 후보 수 : {}",
                result.size(),
                limitExcludedCount,
                throttledCount
        );

        return result;
    }

    /**
     * 한도에 닿았는지 확인한다. 하나라도 맞으면 true
     * - 오늘 쓴 돈 >= 평균 일일예산 × 하루 한도 배수
     * - 이번 달 쓴 돈 >= 평균 일일예산 × 월 한도 배수
     */
    private boolean isLimitReached(AdvertisementSpend spend, BigDecimal averageDailyBudget) {
        BigDecimal dailyLimit = averageDailyBudget.multiply(biddingPacingProperties.dailyLimitMultiplier());
        BigDecimal monthlyLimit = averageDailyBudget.multiply(biddingPacingProperties.monthlyLimitMultiplier());

        return spend.today().compareTo(dailyLimit) >= 0
                || spend.thisMonth().compareTo(monthlyLimit) >= 0;
    }

    /**
     * 하루 예산 중 현재 시각까지 썼어야 할 비율 (0 ~ 1)
     * = (이미 지난 시간들의 비중 합 + 현재 시의 비중 중 지난 분만큼) / 비중 전체 합
     */
    private BigDecimal calculatePlannedRatio(Instant now) {
        ZonedDateTime time = now.atZone(biddingPacingProperties.zone());
        List<BigDecimal> weights = biddingPacingProperties.hourlyWeights();
        int hour = time.getHour();

        // 이미 지난 시간들의 비중 합 (0시부터 현재 시의 직전 시까지)
        BigDecimal passed = sum(weights.subList(0, hour));

        // 현재 시의 비중 중 지난 분만큼 (현재 시의 비중 * 지난 분 / 60)
        BigDecimal current = weights.get(hour)
                .multiply(BigDecimal.valueOf(time.getMinute()))
                .divide(BigDecimal.valueOf(60), 10, RoundingMode.HALF_UP);

        // 비중 합계가 정확히 100이 아닐 수 있어 실제 합계로 나눈다
        return passed.add(current).divide(sum(weights), 10, RoundingMode.HALF_UP);
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 이번 요청을 건너뛸 확률 (0 ~ 설정한 최대 확률)
     * = (오늘 쓴 돈 + 이번 달 앞서 쓴 돈 - 오늘 현재 시각까지의 계획) / 평균 일일예산
     *
     * - 오늘의 계획만 보면 매일 조금씩 앞서 쓰는 광고가 월 한도에 일찍 닿으므로, 이번 달 앞서 쓴 돈도 더한다
     */
    private double calculateSkipRate(
            AdvertisementSpend spend,
            BigDecimal averageDailyBudget,
            BigDecimal plannedRatio,
            // 이번 달 1일부터 어제까지의 일수
            int passedDays
    ) {
        // 오늘 현재 시각까지 썼어야 할 예산
        BigDecimal planned = averageDailyBudget.multiply(plannedRatio);

        // 이번 달 1일부터 어제까지 쓴 예산과 썼어야 할 예산
        BigDecimal spentUntilYesterday = spend.thisMonth().subtract(spend.today());
        BigDecimal plannedUntilYesterday = averageDailyBudget.multiply(BigDecimal.valueOf(passedDays));

        // 이번 달 오버된 예산. 합계로 비교하므로 적게 쓴 날과 많이 쓴 날은 상쇄된다. 덜 썼다면 0
        BigDecimal monthOver = spentUntilYesterday.subtract(plannedUntilYesterday)
                .max(BigDecimal.ZERO);

        // 현재까지 초과된 예산 = 오늘 쓴 예산 + 이번 달 오버된 예산 - 현재 시각까지 썼어야할 예산
        // 이번 요청에서 광고 후보 선정에서 건너뛸 확률 = 현재까지 초과된 예산 / 평균 일일 예산
        // 하루 예산 대비 초과된 비율을 광고 후보에서 제외될 확률로 쓴다
        return spend.today().add(monthOver).subtract(planned)
                .divide(averageDailyBudget, 10, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO) // 계획보다 덜 썼으면 0
                .min(biddingPacingProperties.maxThrottleRate()) // 설정한 최대 확률을 넘지 않게
                .doubleValue();
    }
}
