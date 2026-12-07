package io.github.hyuk.adsettlement.billing.presentation;

import io.github.hyuk.adsettlement.billing.business.BillingService;
import io.github.hyuk.adsettlement.billing.business.model.BillingDeductionInfo;
import io.github.hyuk.adsettlement.billing.presentation.dto.BillingRequest;
import io.github.hyuk.adsettlement.billing.presentation.dto.BillingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BillingController {
    private final BillingService billingService;

    @PostMapping("/api/v1/billings/deductions")
    public ResponseEntity<BillingResponse> deduction(@RequestBody @Valid BillingRequest request) {
        BillingDeductionInfo billingDeductionInfo = billingService.deduct(request.impressionId());

        BillingResponse response = BillingResponse.from(billingDeductionInfo);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

}
