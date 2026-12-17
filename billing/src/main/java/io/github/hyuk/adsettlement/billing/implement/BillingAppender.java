package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.BillingInfo;
import io.github.hyuk.adsettlement.billing.exception.DuplicateBillingRequestException;
import io.github.hyuk.adsettlement.billing.persistence.Billing;
import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingAppender {
    private final BillingRepository billingRepository;

    public BillingInfo saveCPM(
            Long advertiserId,
            Long advertisementId,
            UUID impressionId,
            BigDecimal billingAmount
    ) {
        return save(
                advertiserId,
                advertisementId,
                impressionId,
                null,
                BillingType.CPM,
                billingAmount
        );
    }

    public void saveCPA(
            Long advertiserId,
            Long advertisementId,
            UUID impressionId,
            UUID conversionId,
            BigDecimal billingAmount
    ) {
        save(
            advertiserId,
            advertisementId,
            impressionId,
            conversionId,
            BillingType.CPA,
            billingAmount
        );
    }

    private BillingInfo save(
            Long advertiserId,
            Long advertisementId,
            UUID impressionId,
            UUID conversionId,
            BillingType billingType,
            BigDecimal billingAmount
    ) {
        Billing billing = Billing.create(
                advertiserId,
                advertisementId,
                impressionId,
                conversionId,
                billingType,
                billingAmount
        );

        try {
            Billing savedBilling = billingRepository.saveAndFlush(billing);

            return BillingMapper.toInfo(savedBilling);

        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateImpression(exception)) {
                throw new DuplicateBillingRequestException(
                        "이미 과금 처리된 광고 노출입니다."
                        + " impressionId: " + impressionId
                        + ", advertisementId: " + advertisementId
                        + ", advertiserId: " + advertiserId
                );
            }

            throw exception;
        }
    }

    private boolean isDuplicateImpression(Throwable exception) {
        while (exception != null) {
            if (exception instanceof org.hibernate.exception.ConstraintViolationException ex) {
                return "uk_billing_impression".equals(ex.getConstraintName());
            }
            exception = exception.getCause();
        }
        return false;
    }
}
