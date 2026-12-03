package com.demo.iot.web;

import com.demo.iot.repo.DeviceRepository;
import com.demo.iot.service.AlarmService;
import com.demo.iot.service.SseHub;
import com.demo.iot.service.TelemetryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final DeviceRepository deviceRepo;
    private final TelemetryService telemetryService;
    private final AlarmService alarmService;
    private final SseHub hub;

    public StatsController(DeviceRepository deviceRepo, TelemetryService telemetryService,
                           AlarmService alarmService, SseHub hub) {
        this.deviceRepo = deviceRepo;
        this.telemetryService = telemetryService;
        this.alarmService = alarmService;
        this.hub = hub;
    }

    public record StatsDto(
            long totalDevices,
            long onlineDevices,
            long messagesToday,
            double messageRate,
            long openAlarms,
            int liveConnections) {
    }

    @GetMapping
    public StatsDto stats() {
        Instant startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant();
        long last10s = telemetryService.messagesSince(Instant.now().minus(10, ChronoUnit.SECONDS));

        return new StatsDto(
                deviceRepo.count(),
                deviceRepo.countByOnlineTrue(),
                telemetryService.messagesSince(startOfDay),
                Math.round(last10s / 10.0 * 10) / 10.0,
                alarmService.openCount(),
                hub.connections()
        );
    }
}
