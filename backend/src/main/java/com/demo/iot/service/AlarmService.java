package com.demo.iot.service;

import com.demo.iot.model.Alarm;
import com.demo.iot.model.Device;
import com.demo.iot.model.TelemetryPoint;
import com.demo.iot.repo.AlarmRepository;
import com.demo.iot.web.dto.AlarmDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 规则引擎（阈值版）。
 * 真实现场一般用「设备型号 + 测点 + 上下限 + 持续时长」配置化规则，
 * Demo 里写成硬编码规则，突出的是「同一规则 OPEN 期间不重复告警」这个去重逻辑。
 */
@Service
public class AlarmService {

    private final AlarmRepository repo;
    private final SseHub hub;

    public AlarmService(AlarmRepository repo, SseHub hub) {
        this.repo = repo;
        this.hub = hub;
    }

    @Transactional
    public void evaluate(Device d, TelemetryPoint p) {
        if ("COLD".equals(d.type)) {
            if (p.temperature > 5) {
                raise(d, p, "CRITICAL", "COLD_TEMP_HIGH",
                        "冷库温度超过上限 5°C，当前 " + fmt(p.temperature) + "°C", p.temperature);
            }
        } else if (p.temperature > 38) {
            raise(d, p, "CRITICAL", "HIGH_TEMPERATURE",
                    "设备温度超过 38°C，当前 " + fmt(p.temperature) + "°C", p.temperature);
        }

        if (p.voltage < 205) {
            raise(d, p, "WARNING", "LOW_VOLTAGE",
                    "供电电压偏低，当前 " + fmt(p.voltage) + "V", p.voltage);
        }

        if (p.rssi < -85) {
            raise(d, p, "WARNING", "WEAK_SIGNAL",
                    "信号强度弱，当前 " + p.rssi + " dBm", p.rssi);
        }
    }

    private void raise(Device d, TelemetryPoint p, String severity, String rule, String message, double value) {
        // 同一设备同一规则在 OPEN 状态下不重复产生告警 —— 否则 2 秒一条会刷屏
        if (repo.existsByDeviceIdAndRuleAndStatus(d.id, rule, "OPEN")) {
            return;
        }
        Alarm a = new Alarm();
        a.deviceId = d.id;
        a.deviceName = d.name;
        a.ts = p.ts;
        a.severity = severity;
        a.rule = rule;
        a.message = message;
        a.value = value;
        a.status = "OPEN";
        repo.save(a);
        hub.publish("alarm", AlarmDto.from(a));
    }

    public List<AlarmDto> list(String status) {
        List<Alarm> alarms = status == null || status.isBlank()
                ? repo.findTop100ByOrderByTsDesc()
                : repo.findByStatusOrderByTsDesc(status.toUpperCase());
        return alarms.stream().map(AlarmDto::from).toList();
    }

    @Transactional
    public AlarmDto ack(Long id) {
        Alarm a = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("告警不存在: " + id));
        a.status = "ACKED";
        repo.save(a);
        hub.publish("alarm", AlarmDto.from(a));
        return AlarmDto.from(a);
    }

    public long openCount() {
        return repo.countByStatus("OPEN");
    }

    private static String fmt(double v) {
        return String.format("%.1f", v);
    }
}
