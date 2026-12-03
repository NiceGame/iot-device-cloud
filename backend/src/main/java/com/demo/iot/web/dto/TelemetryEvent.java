package com.demo.iot.web.dto;

import com.demo.iot.model.TelemetryPoint;

import java.time.Instant;

public record TelemetryEvent(
        String deviceId,
        Instant ts,
        double temperature,
        double humidity,
        double voltage,
        int rssi
) {
    public static TelemetryEvent from(TelemetryPoint p) {
        return new TelemetryEvent(p.deviceId, p.ts, p.temperature, p.humidity, p.voltage, p.rssi);
    }
}
