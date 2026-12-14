package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.CreativeFormat;
import io.github.hyuk.adsettlement.advertising.persistence.enums.CreativeSize;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 소재: 사용자 눈에 실제로 보이는 광고 그림 한 장
 * - 광고(Advertisement)는 예산·단가·기간 같은 집행 설정이고, 소재는 그 광고로 실제로 보여 줄 그림이다
 * - 광고 하나에 소재 여러 개가 붙고, 같은 크기 소재도 여러 개 둘 수 있다
 */
@Entity
@Table(name = "creative")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Creative {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "creative_id")
    private Long creativeId;
    @Column(name = "advertisement_id", nullable = false)
    private Long advertisementId;
    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 20)
    private CreativeFormat format;
    @Enumerated(EnumType.STRING)
    @Column(name = "size", nullable = false, length = 30)
    private CreativeSize size;
    @Column(name = "image_url", nullable = false, columnDefinition = "TEXT")
    private String imageUrl;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static Creative create(Long advertisementId, CreativeSize size, String imageUrl) {
        Creative creative = new Creative();

        creative.advertisementId = advertisementId;
        // 형식은 배너만 지원한다
        creative.format = CreativeFormat.BANNER;
        creative.size = size;
        creative.imageUrl = imageUrl;
        creative.createdAt = Instant.now();

        return creative;
    }
}
