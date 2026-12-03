package com.demo.iot.web.dto;

import com.demo.iot.model.Device;

import java.time.Instant;
import java.time.Duration;

public record DeviceDto(
        String id,
        String name,
        String type,
        String location,
        String firmware,
        String status,
        Instant lastSeen,
        Double temperature,
        Double humidity,
        Double voltage,
        Integer rssi,
        long silentSeconds
) {
    public static DeviceDto from(Device d) {
        Instant seen = d.lastSeen;
        long silent = seen == null ? -1 : Duration.between(seen, Instant.now()).toSeconds();
        String status = d.online && (silent >= 0 && silent < 60) ? "ONLINE" : "OFFLINE";
        return new DeviceDto(
                d.id, d.name, d.type, d.location, d.firmware,
                status, seen, d.temperature, d.humidity, d.voltage, d.rssi, silent
        );
    }
}
