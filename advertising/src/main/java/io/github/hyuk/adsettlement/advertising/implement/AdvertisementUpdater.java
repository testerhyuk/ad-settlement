package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotBannedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotPausedException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvertisementUpdater {
    private final AdvertisementRepository advertisementRepository;

    public boolean suspend(Long advertisementId) {
        return advertisementRepository.suspend(advertisementId) > 0;
    }

    public void ban(Long advertisementId) {
        if (advertisementRepository.ban(advertisementId) == 0) {
            throw notFound(advertisementId);
        }
    }

    // BANNED인 광고만 PAUSED로 바꾼다. 과금 실패로 멈춘 SUSPENDED는 풀 수 없다
    public void unban(Long advertisementId) {
        if (advertisementRepository.unban(advertisementId) == 0) {
            validateExists(advertisementId);

            throw new AdvertisementNotBannedException("약관 위반으로 중지된 광고가 아닙니다. advertisementId=" + advertisementId);
        }
    }

    // PAUSED인 광고만 ACTIVE로 바꾼다. BANNED, SUSPENDED 광고를 광고주가 직접 켤 수 없다
    public void resume(Long advertisementId) {
        if (advertisementRepository.resume(advertisementId) == 0) {
            validateExists(advertisementId);

            throw new AdvertisementNotPausedException("일시 중지된 광고가 아닙니다. advertisementId=" + advertisementId);
        }
    }

    private void validateExists(Long advertisementId) {
        if (!advertisementRepository.existsById(advertisementId)) {
            throw notFound(advertisementId);
        }
    }

    private AdvertisementNotFoundException notFound(Long advertisementId) {
        return new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=" + advertisementId);
    }
}
