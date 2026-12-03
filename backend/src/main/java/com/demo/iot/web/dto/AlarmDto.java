package com.demo.iot.web.dto;

import com.demo.iot.model.Alarm;

import java.time.Instant;

public record AlarmDto(
        Long id,
        String deviceId,
        String deviceName,
        Instant ts,
        String severity,
        String rule,
        String message,
        double value,
        String status
) {
    public static AlarmDto from(Alarm a) {
        return new AlarmDto(a.id, a.deviceId, a.deviceName, a.ts, a.severity, a.rule, a.message, a.value, a.status);
    }
}
