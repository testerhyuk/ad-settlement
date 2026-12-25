package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate.CreativeInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("소재 선택 테스트")
class CreativeSelectorTest {
    private final RandomGenerator randomGenerator = mock(RandomGenerator.class);
    private final CreativeSelector creativeSelector = new CreativeSelector(randomGenerator);

    private final CreativeInfo otherSize = create(1L, "BANNER", "MEDIUM_RECTANGLE");
    private final CreativeInfo first = create(2L, "BANNER", "LEADERBOARD");
    private final CreativeInfo otherFormat = create(3L, "VIDEO", "LEADERBOARD");
    private final CreativeInfo second = create(4L, "BANNER", "LEADERBOARD");

    @Test
    @DisplayName("형식과 크기가 모두 맞는 소재 중에서 난수가 가리키는 소재를 고른다")
    void select() {
        // given: 맞는 소재는 2개뿐이므로 난수 범위도 2다
        when(randomGenerator.nextInt(2)).thenReturn(0, 1);
        List<CreativeInfo> creatives = List.of(otherSize, first, otherFormat, second);

        // when & then
        assertEquals(first, creativeSelector.select(creatives, "BANNER", "LEADERBOARD"));
        assertEquals(second, creativeSelector.select(creatives, "BANNER", "LEADERBOARD"));
    }

    private static CreativeInfo create(Long creativeId, String format, String size) {
        return new CreativeInfo(creativeId, format, size, "https://cdn.example.com/" + creativeId + ".png");
    }
}
