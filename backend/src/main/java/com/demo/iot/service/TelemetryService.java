package com.demo.iot.service;

import com.demo.iot.model.Device;
import com.demo.iot.model.TelemetryPoint;
import com.demo.iot.repo.DeviceRepository;
import com.demo.iot.repo.TelemetryRepository;
import com.demo.iot.web.dto.TelemetryEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 遥测写入 + 查询 + 过期清理。
 * 真实项目里这条链路是：MQTT -> 解析 -> 时序库(TDengine/InfluxDB) -> 规则引擎 -> 告警。
 * Demo 用 H2 存，保留 app.retention.hours 小时，够演示。
 */
@Service
public class TelemetryService {

    private final TelemetryRepository telemetryRepo;
    private final DeviceRepository deviceRepo;
    private final AlarmService alarmService;
    private final SseHub hub;

    @Value("${app.retention.hours:2}")
    private int retentionHours;

    public TelemetryService(TelemetryRepository telemetryRepo, DeviceRepository deviceRepo,
                            AlarmService alarmService, SseHub hub) {
        this.telemetryRepo = telemetryRepo;
        this.deviceRepo = deviceRepo;
        this.alarmService = alarmService;
        this.hub = hub;
    }

    @Transactional
    public void ingest(String deviceId, double temperature, double humidity, double voltage, int rssi) {
        Device device = deviceRepo.findById(deviceId).orElse(null);
        if (device == null) {
            return;
        }

        Instant now = Instant.now();

        TelemetryPoint p = new TelemetryPoint();
        p.deviceId = deviceId;
        p.ts = now;
        p.temperature = round(temperature);
        p.humidity = round(humidity);
        p.voltage = round(voltage);
        p.rssi = rssi;
        telemetryRepo.save(p);

        device.lastSeen = now;
        device.online = true;
        device.temperature = p.temperature;
        device.humidity = p.humidity;
        device.voltage = p.voltage;
        device.rssi = rssi;
        deviceRepo.save(device);

        hub.publish("telemetry", TelemetryEvent.from(p));
        alarmService.evaluate(device, p);
    }

    public List<TelemetryEvent> history(String deviceId, int limit) {
        int size = Math.min(Math.max(limit, 1), 200);
        List<TelemetryPoint> points = new ArrayList<>(telemetryRepo.findTop200ByDeviceIdOrderByTsDesc(deviceId));
        Collections.reverse(points);
        if (points.size() > size) {
            points = points.subList(points.size() - size, points.size());
        }
        return points.stream().map(TelemetryEvent::from).toList();
    }

    public long messagesSince(Instant since) {
        return telemetryRepo.countByTsAfter(since);
    }

    @Scheduled(fixedRate = 300_000)
    @Transactional
    public void purge() {
        telemetryRepo.deleteOlderThan(Instant.now().minus(retentionHours, ChronoUnit.HOURS));
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
