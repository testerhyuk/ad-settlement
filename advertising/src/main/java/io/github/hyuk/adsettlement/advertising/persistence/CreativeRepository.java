package io.github.hyuk.adsettlement.advertising.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreativeRepository extends JpaRepository<Creative, Long> {
    List<Creative> findAllByAdvertisementId(Long advertisementId);

    @Query(value = """
    SELECT c.*
    FROM creative c
    WHERE c.advertisement_id IN (:advertisementIds)
        AND c.format IN (:formats)
        AND c.size IN (:sizes)
    """, nativeQuery = true)
    List<Creative> findCandidatesByAdvertisementId(
            @Param("advertisementIds") List<Long> advertisementIds,
            @Param("formats") List<String> formats,
            @Param("sizes") List<String> sizes
    );
}
