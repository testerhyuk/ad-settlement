package io.github.hyuk.adsettlement.bidding.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AdSelectionRepository extends JpaRepository<AdSelection, UUID> {
}
