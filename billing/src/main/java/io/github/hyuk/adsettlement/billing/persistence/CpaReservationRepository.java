package io.github.hyuk.adsettlement.billing.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CpaReservationRepository extends JpaRepository<CpaReservation, UUID> {
}
