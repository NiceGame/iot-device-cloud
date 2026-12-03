package com.demo.iot.service;

import com.demo.iot.model.Device;
import com.demo.iot.repo.DeviceRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 内置设备模拟器：不装 EMQX、不接硬件也能把整条链路跑起来。
 * 这是作品集能不能"一键演示"的关键 —— 面试官/客户不会为了看 demo 去装中间件。
 */
@Service
public class SimulatorService {

    private static final Logger log = LoggerFactory.getLogger(SimulatorService.class);

    private final DeviceRepository deviceRepo;
    private final TelemetryService telemetryService;

    @Value("${app.simulator.enabled:true}")
    private boolean enabled;

    /** 每个设备的基准值：温度 / 湿度 / 电压 / 信号 */
    private final Map<String, double[]> base = new HashMap<>();

    public SimulatorService(DeviceRepository deviceRepo, TelemetryService telemetryService) {
        this.deviceRepo = deviceRepo;
        this.telemetryService = telemetryService;
    }

    @PostConstruct
    public void seed() {
        if (deviceRepo.count() > 0) {
            return;
        }
        List<Device> devices = List.of(
                device("DEV-1001", "1F 车间温湿度 A-01", "SENSOR", "1 号车间", "v1.4.2"),
                device("DEV-1002", "1F 车间温湿度 A-02", "SENSOR", "1 号车间", "v1.4.2"),
                device("DEV-1003", "2F 注塑机温度 T-03", "SENSOR", "2 号车间", "v1.3.9"),
                device("DEV-1004", "3F 装配线温湿度 A-03", "SENSOR", "3 号车间", "v1.4.2"),
                device("DEV-1005", "冷库温度 C-01", "COLD", "冷库 A 区", "v2.0.1"),
                device("DEV-1006", "冷库温度 C-02", "COLD", "冷库 B 区", "v2.0.1"),
                device("DEV-1007", "冷库湿度 C-03", "COLD", "冷库 B 区", "v2.0.0"),
                device("DEV-1008", "配电房电表 M-01", "METER", "配电房", "v1.1.0"),
                device("DEV-1009", "配电房电表 M-02", "METER", "配电房", "v1.1.0"),
                device("DEV-1010", "空压机电压 M-03", "METER", "动力站", "v1.1.0"),
                device("DEV-1011", "边缘网关 G-01", "GATEWAY", "1 号车间", "v3.2.0"),
                device("DEV-1012", "边缘网关 G-02", "GATEWAY", "2 号车间", "v3.2.0")
        );
        deviceRepo.saveAll(devices);

        for (Device d : devices) {
            base.put(d.id, baseOf(d.type));
        }
        log.info("已初始化 {} 台虚拟设备，模拟器启动", devices.size());
    }

    @Scheduled(fixedRateString = "${app.simulator.tick-ms:2000}")
    public void tick() {
        if (!enabled || base.isEmpty()) {
            return;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();

        for (Map.Entry<String, double[]> e : base.entrySet()) {
            double[] b = e.getValue();
            double temperature = b[0] + r.nextDouble(-0.4, 0.4);
            double humidity = b[1] + r.nextDouble(-1.5, 1.5);
            double voltage = b[2] + r.nextDouble(-2.0, 2.0);
            int rssi = (int) Math.round(b[3] + r.nextDouble(-3, 3));

            // 偶发异常：让告警面板真的会有东西
            if (r.nextDouble() < 0.02) {
                temperature += r.nextDouble(10, 18);
            }
            if (r.nextDouble() < 0.01) {
                voltage -= r.nextDouble(12, 25);
            }
            if (r.nextDouble() < 0.01) {
                rssi -= 30;
            }

            telemetryService.ingest(e.getKey(), temperature, humidity, voltage, rssi);
        }
    }

    private Device device(String id, String name, String type, String location, String firmware) {
        Device d = new Device();
        d.id = id;
        d.name = name;
        d.type = type;
        d.location = location;
        d.firmware = firmware;
        d.createdAt = Instant.now();
        return d;
    }

    private static double[] baseOf(String type) {
        return switch (type) {
            case "COLD" -> new double[]{-18.0, 65.0, 228.0, -70};
            case "METER" -> new double[]{32.0, 40.0, 230.0, -55};
            case "GATEWAY" -> new double[]{28.0, 45.0, 226.0, -50};
            default -> new double[]{24.0, 55.0, 225.0, -60};
        };
    }
}
