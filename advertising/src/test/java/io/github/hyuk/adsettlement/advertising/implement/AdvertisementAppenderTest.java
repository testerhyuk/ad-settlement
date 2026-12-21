package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementCategoryException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTypeException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementCategory;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementTopic;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("광고 저장 테스트")
class AdvertisementAppenderTest {

    @Mock
    private AdvertisementRepository advertisementRepository;

    @InjectMocks
    private AdvertisementAppender advertisementAppender;

    @Test
    @DisplayName("문자열로 받은 상태·타입·주제·카테고리를 enum으로 바꿔 저장한다")
    void append() {
        // given
        when(advertisementRepository.save(any(Advertisement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        AdvertisementInfo info = append("ACTIVE", "PURCHASE", new TreeSet<>(List.of("DATING", "ALCOHOL")));

        // then
        ArgumentCaptor<Advertisement> captor = ArgumentCaptor.forClass(Advertisement.class);
        verify(advertisementRepository).save(captor.capture());

        assertEquals(
                new TreeSet<>(List.of(AdvertisementCategory.ALCOHOL, AdvertisementCategory.DATING)),
                captor.getValue().getCategories()
        );
        assertEquals(
                new TreeSet<>(List.of(AdvertisementTopic.SPORTS, AdvertisementTopic.GAME)),
                captor.getValue().getTopics()
        );
        assertEquals(BigDecimal.valueOf(50_000), info.averageDailyBudget());
        assertEquals(new TreeSet<>(List.of("GAME", "SPORTS")), info.topics());
        assertEquals("ACTIVE", info.status());
        assertEquals("PURCHASE", info.advertisementType());
        assertEquals(new TreeSet<>(List.of("ALCOHOL", "DATING")), info.categories());
    }

    @Test
    @DisplayName("카테고리가 빈 목록이면 카테고리 없는 일반 광고로 저장한다")
    void appendWithEmptyCategories() {
        // given
        when(advertisementRepository.save(any(Advertisement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        AdvertisementInfo info = append("ACTIVE", "PURCHASE", new TreeSet<>());

        // then
        assertTrue(info.categories().isEmpty());
    }

    @Test
    @DisplayName("잘못된 광고 상태값이면 예외가 발생하고 저장하지 않는다")
    void appendWithInvalidStatus() {
        assertThrows(
                InvalidAdvertisementStatusException.class,
                () -> append("INVALID", "PURCHASE", new TreeSet<>())
        );

        verifyNoInteractions(advertisementRepository);
    }

    @Test
    @DisplayName("잘못된 광고 타입이면 예외가 발생하고 저장하지 않는다")
    void appendWithInvalidType() {
        assertThrows(
                InvalidAdvertisementTypeException.class,
                () -> append("ACTIVE", "INVALID", new TreeSet<>())
        );

        verifyNoInteractions(advertisementRepository);
    }

    @Test
    @DisplayName("목록에 없는 카테고리가 하나라도 있으면 예외가 발생하고 저장하지 않는다")
    void appendWithInvalidCategory() {
        assertThrows(
                InvalidAdvertisementCategoryException.class,
                () -> append("ACTIVE", "PURCHASE", new TreeSet<>(List.of("ALCOHOL", "FASHION")))
        );

        verifyNoInteractions(advertisementRepository);
    }

    private AdvertisementInfo append(String status, String type, SortedSet<String> categories) {
        return advertisementAppender.append(
                1L, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(50_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                status, type,
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/product", new TreeSet<>(List.of("SPORTS", "GAME")), categories
        );
    }
}
