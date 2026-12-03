package com.demo.iot.web.dto;

import com.demo.iot.model.DeviceCommand;

import java.time.Instant;

public record CommandDto(
        Long id,
        String deviceId,
        String type,
        String payload,
        String status,
        String result,
        Instant createdAt,
        Instant updatedAt
) {
    public static CommandDto from(DeviceCommand c) {
        return new CommandDto(c.id, c.deviceId, c.type, c.payload, c.status, c.result, c.createdAt, c.updatedAt);
    }
}
