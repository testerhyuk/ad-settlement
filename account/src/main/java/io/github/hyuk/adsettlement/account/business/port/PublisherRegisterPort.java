package io.github.hyuk.adsettlement.account.business.port;

import java.util.SortedSet;

public interface PublisherRegisterPort {
    // 등록한 퍼블리셔의 ID를 돌려준다
    Long register(
            String publisherName,
            String siteUrl,
            SortedSet<String> topics,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    );
}
