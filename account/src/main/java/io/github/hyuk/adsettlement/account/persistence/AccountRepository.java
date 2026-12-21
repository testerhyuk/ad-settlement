package io.github.hyuk.adsettlement.account.persistence;

import io.github.hyuk.adsettlement.account.persistence.enums.AccountRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    boolean existsByLoginId(String loginId);

    boolean existsByRole(AccountRole role);

    Optional<Account> findByLoginId(String loginId);
}
