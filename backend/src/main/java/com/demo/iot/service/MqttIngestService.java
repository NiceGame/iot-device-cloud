package com.demo.iot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * 真实 MQTT 接入（只在 profile=mqtt 时启用）。
 *
 * 启动方式：
 *   docker run -d -p 1883:1883 emqx/emqx
 *   mvn spring-boot:run -Dspring-boot.run.profiles=mqtt -Dspring-boot.run.arguments=--app.simulator.enabled=false
 *
 * Topic 约定：devices/{deviceId}/telemetry
 * Payload  ：{"temperature": 24.5, "humidity": 55.2, "voltage": 225.1, "rssi": -61}
 */
@Service
@Profile("mqtt")
public class MqttIngestService implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttIngestService.class);

    private final TelemetryService telemetryService;
    private final ObjectMapper mapper;

    @Value("${app.mqtt.broker-url}")
    private String brokerUrl;

    @Value("${app.mqtt.client-id}")
    private String clientId;

    @Value("${app.mqtt.topic}")
    private String topic;

    private MqttClient client;

    public MqttIngestService(TelemetryService telemetryService, ObjectMapper mapper) {
        this.telemetryService = telemetryService;
        this.mapper = mapper;
    }

    @PostConstruct
    public void start() throws Exception {
        client = new MqttClient(brokerUrl, clientId + "-" + System.currentTimeMillis(), new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        client.setCallback(this);
        client.connect(options);
        log.info("MQTT 已连接 {}，订阅 {}", brokerUrl, topic);
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        try {
            client.subscribe(topic, 1);
            log.info("MQTT 订阅成功（reconnect={}）：{}", reconnect, topic);
        } catch (Exception e) {
            log.error("MQTT 订阅失败", e);
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        try {
            String[] parts = topic.split("/");
            if (parts.length < 2) {
                return;
            }
            String deviceId = parts[1];

            JsonNode json = mapper.readTree(message.getPayload());
            telemetryService.ingest(
                    deviceId,
                    json.path("temperature").asDouble(),
                    json.path("humidity").asDouble(),
                    json.path("voltage").asDouble(),
                    json.path("rssi").asInt()
            );
        } catch (Exception e) {
            log.warn("解析 MQTT 消息失败: {}", e.getMessage());
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT 连接断开，自动重连中… {}", cause == null ? "" : cause.getMessage());
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // 只订阅，不发消息
    }

    @PreDestroy
    public void stop() throws Exception {
        if (client != null && client.isConnected()) {
            client.disconnect();
        }
    }
}
