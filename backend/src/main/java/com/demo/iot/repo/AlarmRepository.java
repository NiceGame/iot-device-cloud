package com.demo.iot.repo;

import com.demo.iot.model.Alarm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlarmRepository extends JpaRepository<Alarm, Long> {

    List<Alarm> findTop100ByOrderByTsDesc();

    List<Alarm> findByStatusOrderByTsDesc(String status);

    boolean existsByDeviceIdAndRuleAndStatus(String deviceId, String rule, String status);

    long countByStatus(String status);
}
