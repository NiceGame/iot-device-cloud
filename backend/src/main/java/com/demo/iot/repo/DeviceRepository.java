package com.demo.iot.repo;

import com.demo.iot.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeviceRepository extends JpaRepository<Device, String> {

    List<Device> findAllByOrderByNameAsc();

    long countByOnlineTrue();
}
