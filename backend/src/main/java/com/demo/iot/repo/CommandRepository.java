package com.demo.iot.repo;

import com.demo.iot.model.DeviceCommand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommandRepository extends JpaRepository<DeviceCommand, Long> {

    List<DeviceCommand> findTop20ByDeviceIdOrderByCreatedAtDesc(String deviceId);

    List<DeviceCommand> findByStatus(String status);
}
