package io.github.hyuk.adsettlement.publisher.persistence;

import io.github.hyuk.adsettlement.publisher.persistence.enums.BlockedCategory;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PublisherStatus;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PublisherTopic;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.SortedSet;
import java.util.TreeSet;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Table(name = "publisher")
public class Publisher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "publisher_id")
    private Long publisherId;
    @Column(name = "publisher_name", nullable = false, length = 100)
    private String publisherName;
    @Column(name = "site_url", nullable = false, length = 255, unique = true)
    private String siteUrl;
    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private PublisherStatus status;
    @Column(name = "topics", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    private SortedSet<PublisherTopic> topics = new TreeSet<>();
    @Column(name = "blocked_categories", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    private SortedSet<BlockedCategory> blockedCategories = new TreeSet<>();
    @Column(name = "blocked_domains", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    private SortedSet<String> blockedDomains = new TreeSet<>();
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    public static Publisher create(
            String publisherName,
            String siteUrl,
            SortedSet<PublisherTopic> topics,
            SortedSet<BlockedCategory> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        Publisher publisher = new Publisher();

        publisher.publisherName = publisherName;
        publisher.siteUrl = siteUrl;
        publisher.status = PublisherStatus.PENDING;
        publisher.topics = topics;
        publisher.blockedCategories = blockedCategories;
        publisher.blockedDomains = blockedDomains;
        publisher.createdAt = Instant.now();

        return publisher;
    }

    public boolean isVerified() {
        return status == PublisherStatus.VERIFIED;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateStatus(PublisherStatus status) {
        this.status = status;
    }

    public void updateTopics(SortedSet<PublisherTopic> topics) {
        this.topics = topics;
    }

    public void updateBlockedCategories(SortedSet<BlockedCategory> blockedCategories) {
        this.blockedCategories = blockedCategories;
    }

    public void updateBlockedDomains(SortedSet<String> blockedDomains) {
        this.blockedDomains = blockedDomains;
    }
}
