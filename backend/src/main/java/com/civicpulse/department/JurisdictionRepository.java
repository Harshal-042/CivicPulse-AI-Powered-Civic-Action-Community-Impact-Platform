package com.civicpulse.department;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JurisdictionRepository extends JpaRepository<Jurisdiction, Long> {
    List<Jurisdiction> findAllByOrderByCodeAsc();
    Optional<Jurisdiction> findByCode(String code);

    @Query(value = """
            SELECT * FROM jurisdictions j
            WHERE j.boundary_geom IS NOT NULL
              AND ST_Contains(j.boundary_geom, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326))
            ORDER BY j.code ASC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Jurisdiction> findContainingPoint(@Param("lat") double lat, @Param("lng") double lng);

    @Query(value = """
            SELECT * FROM jurisdictions j
            WHERE j.center_point IS NOT NULL
              AND ST_DWithin(
                    j.center_point,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                    (j.radius_km + 1.5) * 1000.0
                  )
            ORDER BY ST_Distance(j.center_point, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography) ASC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Jurisdiction> findNearestWithinRadius(@Param("lat") double lat, @Param("lng") double lng);
}
