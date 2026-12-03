package com.demo.iot.repo;

import com.demo.iot.model.TelemetryPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface TelemetryRepository extends JpaRepository<TelemetryPoint, Long> {

    List<TelemetryPoint> findTop200ByDeviceIdOrderByTsDesc(String deviceId);

    long countByTsAfter(Instant ts);

    @Modifying
    @Transactional
    @Query("delete from TelemetryPoint t where t.ts < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
