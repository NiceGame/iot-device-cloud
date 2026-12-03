package com.demo.iot.service;

import com.demo.iot.model.DeviceCommand;
import com.demo.iot.repo.CommandRepository;
import com.demo.iot.repo.DeviceRepository;
import com.demo.iot.web.dto.CommandDto;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * 下行指令。真实项目里 PENDING -> SENT 是通过 MQTT publish 完成，
 * ACKED 由设备回执驱动；这里用定时任务模拟设备回执，方便演示状态机。
 */
@Service
public class CommandService {

    private static final Set<String> ALLOWED = Set.of("REBOOT", "CALIBRATE", "SET_REPORT_INTERVAL");

    private final CommandRepository repo;
    private final DeviceRepository deviceRepo;
    private final SseHub hub;

    public CommandService(CommandRepository repo, DeviceRepository deviceRepo, SseHub hub) {
        this.repo = repo;
        this.deviceRepo = deviceRepo;
        this.hub = hub;
    }

    @Transactional
    public CommandDto create(String deviceId, String type, String payload) {
        deviceRepo.findById(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("设备不存在: " + deviceId));
        if (!ALLOWED.contains(type)) {
            throw new IllegalArgumentException("不支持的指令类型: " + type);
        }

        Instant now = Instant.now();
        DeviceCommand c = new DeviceCommand();
        c.deviceId = deviceId;
        c.type = type;
        c.payload = payload == null ? "" : payload;
        c.status = "PENDING";
        c.createdAt = now;
        c.updatedAt = now;
        repo.save(c);
        hub.publish("command", CommandDto.from(c));
        return CommandDto.from(c);
    }

    public List<CommandDto> history(String deviceId) {
        return repo.findTop20ByDeviceIdOrderByCreatedAtDesc(deviceId).stream().map(CommandDto::from).toList();
    }

    /** 每 500ms 推进一次状态机：PENDING ->(2s) SENT ->(3s) ACKED */
    @Scheduled(fixedRate = 500)
    @Transactional
    public void advance() {
        Instant now = Instant.now();

        for (DeviceCommand c : repo.findByStatus("PENDING")) {
            if (c.createdAt.plusSeconds(2).isBefore(now)) {
                c.status = "SENT";
                c.updatedAt = now;
                repo.save(c);
                hub.publish("command", CommandDto.from(c));
            }
        }

        for (DeviceCommand c : repo.findByStatus("SENT")) {
            if (c.updatedAt.plusSeconds(3).isBefore(now)) {
                c.status = "ACKED";
                c.result = "OK";
                c.updatedAt = now;
                repo.save(c);
                hub.publish("command", CommandDto.from(c));
            }
        }
    }
}
