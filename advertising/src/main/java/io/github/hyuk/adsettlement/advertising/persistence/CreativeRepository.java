package io.github.hyuk.adsettlement.advertising.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreativeRepository extends JpaRepository<Creative, Long> {
    List<Creative> findAllByAdvertisementId(Long advertisementId);
}
