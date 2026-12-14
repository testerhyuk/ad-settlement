package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.InvalidCreativeSizeException;
import io.github.hyuk.adsettlement.advertising.persistence.Creative;
import io.github.hyuk.adsettlement.advertising.persistence.CreativeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("소재 저장 테스트")
class CreativeAppenderTest {

    @Mock
    private CreativeRepository creativeRepository;

    @InjectMocks
    private CreativeAppender creativeAppender;

    @Test
    @DisplayName("크기를 enum으로 바꾸고 형식은 BANNER로 저장한다")
    void append() {
        // given
        when(creativeRepository.save(any(Creative.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        CreativeInfo info = creativeAppender.append(10L, "LEADERBOARD", "https://cdn.example.com/a.png");

        // then
        assertEquals(10L, info.advertisementId());
        assertEquals("BANNER", info.format());
        assertEquals("LEADERBOARD", info.size());
        assertEquals("https://cdn.example.com/a.png", info.imageUrl());
        assertNotNull(info.createdAt());
    }

    @Test
    @DisplayName("잘못된 소재 크기면 예외가 발생하고 저장하지 않는다")
    void appendWithInvalidSize() {
        assertThrows(
                InvalidCreativeSizeException.class,
                () -> creativeAppender.append(10L, "300x250", "https://cdn.example.com/a.png")
        );

        verifyNoInteractions(creativeRepository);
    }
}
