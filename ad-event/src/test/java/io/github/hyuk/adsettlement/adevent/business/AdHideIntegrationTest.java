package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.VisitorIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.support.AdEventTestApplicationConfig;
import io.github.hyuk.adsettlement.adevent.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * 그만 보기 저장과 숨긴 광고주 조회를 실제 DB로 확인한다
 * - bidding, advertising 조회는 Mock으로 대신한다
 */
@SpringBootTest(
        classes = AdEventTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false"
        }
)
class AdHideIntegrationTest extends PostgresTestContainerConfig {

    @Autowired
    private AdHideService adHideService;

    @Autowired
    private AdHideQueryService adHideQueryService;

    @Autowired
    private AdSelectionQueryPort adSelectionQueryPort;

    @Autowired
    private AdvertisementQueryPort advertisementQueryPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("TRUNCATE TABLE ad_selection CASCADE");

        reset(adSelectionQueryPort, advertisementQueryPort);
    }

    // ===== 저장 =====

    @Test
    void 노출에서_찾은_방문자_광고주_광고로_숨김_기록을_저장한다() {
        // given
        UUID visitorId = UUID.randomUUID();
        UUID impressionId = createImpressionFor(visitorId, 100L, 1L);

        // when
        adHideService.saveHide(impressionId, "NOT_INTERESTED");

        // then
        var row = jdbcTemplate.queryForMap(
                "SELECT * FROM ad_hide WHERE impression_id = ?",
                impressionId
        );

        assertEquals(visitorId, row.get("visitor_id"));
        assertEquals(1L, row.get("advertiser_id"));
        assertEquals(100L, row.get("advertisement_id"));
        assertEquals("NOT_INTERESTED", row.get("reason"));
    }

    @Test
    void 두_번_눌러도_기록은_하나이고_처음_고른_이유를_유지한다() {
        // given
        UUID impressionId = createImpressionFor(UUID.randomUUID(), 100L, 1L);

        // when
        adHideService.saveHide(impressionId, "NOT_INTERESTED");
        adHideService.saveHide(impressionId, "INAPPROPRIATE");

        // then
        assertEquals(1, countHides(impressionId));
        assertEquals(
                "NOT_INTERESTED",
                jdbcTemplate.queryForObject(
                        "SELECT reason FROM ad_hide WHERE impression_id = ?",
                        String.class,
                        impressionId
                )
        );
    }

    @Test
    void visitorId가_없는_노출이면_저장하지_않는다() {
        // given
        UUID impressionId = createImpressionFor(null, 100L, 1L);

        // when & then
        assertThrows(
                VisitorIdNotFoundException.class,
                () -> adHideService.saveHide(impressionId, "NOT_INTERESTED")
        );

        assertEquals(0, countHides(impressionId));
    }

    @Test
    void 동시에_여러_번_눌러도_예외_없이_기록은_하나만_저장된다() throws Exception {
        // given
        UUID impressionId = createImpressionFor(UUID.randomUUID(), 100L, 1L);

        int requestCount = 10;

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(requestCount)) {
            List<Future<?>> futures = new ArrayList<>();

            try {
                // when
                for (int i = 0; i < requestCount; i++) {
                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("동시 요청 시작 대기 시간 초과");
                        }

                        adHideService.saveHide(impressionId, "TOO_FREQUENT");
                        return null;
                    }));
                }

                assertTrue(ready.await(10, TimeUnit.SECONDS));
                start.countDown();

                // 하나라도 예외가 나면 future.get()이 던진다
                for (Future<?> future : futures) {
                    future.get(30, TimeUnit.SECONDS);
                }

                // then
                assertEquals(1, countHides(impressionId));
            } finally {
                start.countDown();
            }
        }
    }

    // ===== 숨긴 광고주 조회 =====

    @Test
    void 기간_안에_숨긴_광고주를_중복_없이_조회한다() {
        // given
        UUID visitorId = UUID.randomUUID();
        Instant now = Instant.now();

        // 같은 광고주를 두 번 숨김
        insertHide(visitorId, 1L, 100L, now.minus(Duration.ofDays(1)));
        insertHide(visitorId, 1L, 101L, now.minus(Duration.ofDays(2)));
        insertHide(visitorId, 2L, 200L, now.minus(Duration.ofDays(89)));

        // when
        List<Long> result = adHideQueryService.getHiddenAdvertiserIds(visitorId);

        // then
        assertEquals(2, result.size());
        assertTrue(result.containsAll(List.of(1L, 2L)));
    }

    @Test
    void 기간이_지난_기록과_다른_방문자의_기록은_빠진다() {
        // given
        UUID visitorId = UUID.randomUUID();
        Instant now = Instant.now();

        insertHide(visitorId, 1L, 100L, now.minus(Duration.ofDays(1)));
        // 90일 지남
        insertHide(visitorId, 3L, 300L, now.minus(Duration.ofDays(91)));
        // 다른 방문자
        insertHide(UUID.randomUUID(), 4L, 400L, now.minus(Duration.ofDays(1)));

        // when
        List<Long> result = adHideQueryService.getHiddenAdvertiserIds(visitorId);

        // then
        assertEquals(List.of(1L), result);
    }

    @Test
    void 숨긴_적_없는_방문자면_빈_목록을_반환한다() {
        // when
        List<Long> result = adHideQueryService.getHiddenAdvertiserIds(UUID.randomUUID());

        // then
        assertTrue(result.isEmpty());
    }

    // ===== 준비 =====

    /** 선정 기록과 노출을 만들고, 선정 기록의 visitorId·광고·광고주 조회를 Mock으로 정한다 */
    private UUID createImpressionFor(UUID visitorId, Long advertisementId, Long advertiserId) {
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = insertImpression(adSelectionId);

        when(adSelectionQueryPort.findVisitorId(adSelectionId))
                .thenReturn(Optional.ofNullable(visitorId));
        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);
        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        return impressionId;
    }

    private UUID insertImpression(UUID adSelectionId) {
        UUID impressionId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO ad_selection (ad_selection_id) VALUES (?)",
                adSelectionId
        );
        jdbcTemplate.update(
                "INSERT INTO ad_impression (impression_id, ad_selection_id, received_at) VALUES (?, ?, NOW())",
                impressionId,
                adSelectionId
        );

        return impressionId;
    }

    /** 조회 테스트용. 숨긴 시각을 정해서 바로 넣는다 */
    private void insertHide(UUID visitorId, Long advertiserId, Long advertisementId, Instant receivedAt) {
        UUID impressionId = insertImpression(UUID.randomUUID());

        jdbcTemplate.update(
                """
                INSERT INTO ad_hide (
                    hide_id, impression_id, visitor_id, advertiser_id,
                    advertisement_id, reason, received_at
                )
                VALUES (?, ?, ?, ?, ?, 'NOT_INTERESTED', ?)
                """,
                UUID.randomUUID(),
                impressionId,
                visitorId,
                advertiserId,
                advertisementId,
                Timestamp.from(receivedAt)
        );
    }

    private int countHides(UUID impressionId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ad_hide WHERE impression_id = ?",
                Integer.class,
                impressionId
        );
    }
}
