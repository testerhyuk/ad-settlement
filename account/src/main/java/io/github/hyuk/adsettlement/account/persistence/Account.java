package io.github.hyuk.adsettlement.account.persistence;

import io.github.hyuk.adsettlement.account.persistence.enums.AccountRole;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "account")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "account_id")
    private Long accountId;
    @Column(name = "login_id", nullable = false, length = 20, unique = true)
    private String loginId;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Column(name = "role", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AccountRole role;
    @Column(name = "advertiser_id", unique = true)
    private Long advertiserId;
    @Column(name = "publisher_id", unique = true)
    private Long publisherId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static Account createAdvertiser(String loginId, String passwordHash, Long advertiserId) {
        Account account = create(loginId, passwordHash, AccountRole.ADVERTISER);

        account.advertiserId = advertiserId;

        return account;
    }

    public static Account createPublisher(String loginId, String passwordHash, Long publisherId) {
        Account account = create(loginId, passwordHash, AccountRole.PUBLISHER);

        account.publisherId = publisherId;

        return account;
    }

    public static Account createAdmin(String loginId, String passwordHash) {
        return create(loginId, passwordHash, AccountRole.ADMIN);
    }

    private static Account create(String loginId, String passwordHash, AccountRole role) {
        Account account = new Account();

        account.loginId = loginId;
        account.passwordHash = passwordHash;
        account.role = role;
        account.createdAt = Instant.now();

        return account;
    }
}
