package io.github.hyuk.adsettlement.adapter.account;

import io.github.hyuk.adsettlement.account.business.port.PublisherRegisterPort;
import io.github.hyuk.adsettlement.publisher.business.PublisherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.SortedSet;

@Component
@RequiredArgsConstructor
public class PublisherRegisterAdapter implements PublisherRegisterPort {
    private final PublisherService publisherService;

    @Override
    public Long register(
            String publisherName,
            String siteUrl,
            SortedSet<String> topics,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        return publisherService.register(
                publisherName,
                siteUrl,
                topics,
                blockedCategories,
                blockedDomains
        ).publisherId();
    }
}
