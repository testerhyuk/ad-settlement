package io.github.hyuk.adsettlement.adevent.support;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 커밋 이후 전달된 전환 이벤트를 기록하는 테스트용 리스너
 * - 실제 과금 리스너와 같은 AFTER_COMMIT 시점에 받으므로, 기록된 횟수 = 실제 전환 과금이 실행될 횟수
 * - 여러 스레드에서 동시에 기록되므로 스레드 안전한 큐를 사용한다
 */
public class ConversionEventRecorder {
    private final Queue<ConversionCollectedEvent> events = new ConcurrentLinkedQueue<>();

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void record(ConversionCollectedEvent event) {
        events.add(event);
    }

    public List<ConversionCollectedEvent> getEvents() {
        return List.copyOf(events);
    }

    public void clear() {
        events.clear();
    }
}
