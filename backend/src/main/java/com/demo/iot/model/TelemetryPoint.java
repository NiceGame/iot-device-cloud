package com.demo.iot.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telemetry", indexes = @Index(name = "idx_tel_device_ts", columnList = "deviceId,ts"))
public class TelemetryPoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String deviceId;

    public Instant ts;

    public double temperature;
    public double humidity;
    public double voltage;
    public int rssi;
}
