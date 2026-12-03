package com.demo.iot.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 下行指令（云 -> 设备）。
 * 状态机：PENDING -> SENT -> ACKED（真实项目里还有 TIMEOUT / FAILED）。
 */
@Entity
@Table(name = "device_commands")
public class DeviceCommand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String deviceId;

    /** REBOOT / CALIBRATE / SET_REPORT_INTERVAL */
    public String type;

    public String payload;

    public Instant createdAt;
    public Instant updatedAt;

    public String status;

    /** 设备回执，演示用 */
    public String result;
}
