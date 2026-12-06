# 设备云 · IoT Device Cloud

> 一套**可一键运行**的设备接入与监控演示系统：设备档案 → 实时遥测 → 阈值告警 → 下行指令 → Vue 可视化大屏。
> 用于展示 Java 后端 + IoT 协议 + 前端交付能力。

**技术栈**：Java 17 · Spring Boot 3.2 · Spring Data JPA · H2 · SSE · Eclipse Paho(MQTT) · Vue 3 · Vite · ECharts

![总览](docs/screenshots/dashboard.jpeg)

![设备详情与下行指令](docs/screenshots/device-detail.jpeg)

---

## 接单说明 / Available for work

10 年 Java 经验，主做 **IoT 设备接入 + 云端监控平台** 的端到端交付。这个仓库就是可运行的交付样本——双击 `start.bat` 即可验证，不需要装 Docker 或 broker。

**可接的活**：设备接入网关（MQTT / Modbus RTU·TCP）· 设备监控大屏（Vue 3 + ECharts）· 告警规则与指令下发 · Java 长期远程驻场 · 从原型到上线

**合作方式**：项目制或长期远程 · 可先做 2–3 周试点 · 远程（中国时区）

**联系我**：
- 邮箱：`kokorodo@sina.com`
- 微信：`beautiful442020`
- 也可以直接在本仓库开 Issue 留言，我会收到通知

> English: Java backend engineer (10 yrs), specializing in IoT device-cloud platforms (MQTT / Modbus, Vue dashboards, Java long-term remote). This repo is a runnable sample of my work. Reach out via email or WeChat above — open an Issue here also works.

---

## English

**IoT Device Cloud** — a one-click runnable device-cloud demo built with Java 17, Spring Boot 3 and Vue 3.

- MQTT ingestion with a built-in simulator (12 virtual devices) — no Docker, no external broker
- Live telemetry, threshold alarms with de-duplication, command downlink with an ACK state machine
- SSE push + Vue 3 / ECharts dark dashboard; H2 by default, JPA makes MySQL/PostgreSQL a config change
- One-click start on Windows; architecture and design trade-offs are documented below

**Available for**: IoT device-cloud platforms, MQTT/Modbus integration, Vue dashboards, alarm rules, Java long-term remote.
**Contact**: `kokorodo@sina.com` · WeChat `beautiful442020` · or open an Issue here.

---

## 真实项目案例（匿名）

**鱼菜共生（Aquaponics）环境监控** — 现场传感器经 Modbus RTU/TCP 接入，云端做实时监测与阈值告警，并兼容「人工录入 + 自动采集」并存的工作方式。客户信息已匿名处理。

---

## 它能演示什么

| 能力 | 演示点 | 对应真实项目里的模块 |
|---|---|---|
| 设备接入 | 12 台虚拟设备每 2 秒上报温度/湿度/电压/信号 | MQTT 采集网关 + 设备影子 |
| 实时推送 | 页面曲线、KPI、告警流实时更新（SSE） | WebSocket / MQTT over WebSocket |
| 阈值告警 | 高温、低压、弱信号；同规则未恢复时不重复告警 | 规则引擎 + 告警去重 |
| 下行指令 | 重启 / 校准 / 改上报周期，状态机 PENDING→SENT→ACKED | 命令下发 + 设备回执 |
| 设备管理 | 列表搜索、状态筛选、详情跳转 | 资产/台账管理 |
| MQTT 可切换 | 换 profile 即从模拟器切到真实 broker | 同一套代码对接现场设备 |

**零外部依赖**：不需要 EMQX、不需要 MySQL、不需要 Docker —— 双击就能跑，这是它能当作品集用的前提。

---

## 架构

```mermaid
flowchart LR
    subgraph 设备侧
        A[传感器 / 电表 / 冷库] --> B[(可选) EMQX MQTT Broker]
    end
    subgraph 云端 Spring Boot
        C[MQTT Ingest<br/>profile=mqtt] --> D[TelemetryService]
        E[内置模拟器<br/>默认启用] --> D
        D --> F[(H2 遥测表<br/>保留 2h)]
        D --> G[AlarmService<br/>阈值规则 + 去重]
        D --> H[SseHub<br/>实时广播]
        G --> I[(H2 告警表)]
        G --> H
        J[CommandService<br/>状态机] --> K[(H2 指令表)]
        J --> H
    end
    H --> L[Vue 3 + ECharts<br/>实时大屏]
    M[REST API] --> N[设备 / 遥测 / 告警 / 指令]
```

**关键取舍（技术评审时用得上）：**

1. **SSE 而不是 WebSocket**：只需要服务端单向推流，SSE 走普通 HTTP、浏览器自带断线重连、运维简单；需要双向下发时才用命令 API + MQTT。
2. **默认内置模拟器**：客户/面试官不会为了看 demo 先去装 broker。模拟器让演示环境自包含；切到 `mqtt` profile 就是真实接入。
3. **告警去重**：2 秒一个采样点，如果不做 `existsByDeviceIdAndRuleAndStatus`，告警表会瞬间刷屏。这是真实项目里最常见的坑之一。
4. **遥测保留 2 小时**：Demo 用 H2 即可；生产中这一层必须换成时序库（TDengine / InfluxDB），关系库只存档案和告警。
5. **命令状态机**：`PENDING → SENT → ACKED` 模拟真实设备回执链路，避免"点了按钮不知道到底有没有下发"。

---

## 启动

### Windows 一键启动（推荐）

双击 `start.bat`，或在 PowerShell 里：

```powershell
.\start.bat
```

脚本会自动检查 Java / Node，构建后端（需要时）、安装前端依赖（首次）、启动两个服务并打开浏览器。
常用参数：`.\start.bat -NoBrowser`、`-Rebuild`、`-SmokeTest`。

### 手动启动（两个终端）

#### 1. 后端

```bash
cd backend
mvn -q -DskipTests package
java -jar target/iot-device-cloud-1.0.0.jar
# 默认 http://localhost:8080，内置模拟器自动造数据
```

#### 2. 前端

```bash
cd frontend
npm install
npm run dev
# 打开 http://localhost:5173
```

前端已配好 `/api` 代理（含 SSE），后端未启动时页面显示 0，不会报错。

**验证后端：**

```bash
curl http://localhost:8080/api/stats
curl http://localhost:8080/api/devices
curl http://localhost:8080/api/alarms?status=OPEN
curl http://localhost:8080/api/stream        # SSE 事件流
```

---

## 演示路径

启动后打开 `http://localhost:5173`，按这个顺序看：

1. 总览页：12 台设备在线、实时 KPI、双轴曲线
2. 等 30 秒：告警流出现高温 / 低压记录
3. 点任意设备：查看历史曲线，下发“重启设备”
4. 观察指令状态：等待下发 → 已下发 → 设备已确认

---

## API 一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/stats` | 在线数、消息速率、今日消息、告警数 |
| GET | `/api/devices?q=&status=` | 设备列表（搜索/筛选） |
| POST | `/api/devices` | 新增设备 |
| GET | `/api/devices/{id}` | 设备详情 |
| GET | `/api/devices/{id}/telemetry?limit=120` | 历史遥测 |
| GET | `/api/devices/{id}/commands` | 指令历史 |
| POST | `/api/devices/{id}/commands` | 下发指令 `{type, payload}` |
| GET | `/api/alarms?status=OPEN` | 告警列表 |
| POST | `/api/alarms/{id}/ack` | 确认告警 |
| GET | `/api/stream` | SSE：`telemetry` / `alarm` / `command` |
| GET | `/actuator/health` | 健康检查 |

---

## 接真实 MQTT Broker

```bash
docker run -d --name emqx -p 1883:1883 emqx/emqx:5.0

cd backend
java -jar target/iot-device-cloud-1.0.0.jar \
  --spring.profiles.active=mqtt \
  --app.simulator.enabled=false \
  --app.mqtt.broker-url=tcp://localhost:1883
```

Topic：`devices/{deviceId}/telemetry`
Payload：`{"temperature":24.5,"humidity":55.2,"voltage":225.1,"rssi":-61}`

> 需要用 `mosquitto_pub` 测试的话，设备 ID 必须已在库里（默认 DEV-1001 ~ DEV-1012）。

---

## 目录结构

```
iot-device-cloud/
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/demo/iot/
│       ├── model/           # Device / TelemetryPoint / Alarm / DeviceCommand
│       ├── repo/            # Spring Data JPA
│       ├── service/         # 采集 / 规则 / 命令 / SSE / 模拟器 / MQTT
│       ├── web/             # REST Controller + DTO
│       └── config/          # CORS
└── frontend/
    └── src/
        ├── views/           # 总览 / 设备详情
        ├── components/      # KPI / 曲线 / 告警 / 设备表
        ├── store.js         # SSE 订阅 + 全局状态
        └── styles.css       # 深色工业风 UI
```

---

## 生产化还要做什么（Roadmap）

- [ ] 遥测落 TDengine/InfluxDB，按设备 + 时间分片，保留策略按天
- [ ] Kafka/Pulsar 做采集缓冲，消费端幂等（设备重传）
- [ ] 设备影子：期望状态 vs 上报状态，指令超时与重试
- [ ] 规则配置化：测点级上下限 + 持续时长 + 静默期
- [ ] 鉴权与多租户：JWT + 租户隔离 + 审计日志
- [ ] Rust 边缘网关：Modbus RTU/TCP → MQTT，本地缓存断点续传
- [x] AI Agent 增量：设备巡检诊断工作流已在独立仓库 [`ai-agent-workflow`](https://github.com/NiceGame/ai-agent-workflow) 落地

---

## 相关仓库

- [`modbus-mqtt-gateway`](https://github.com/NiceGame/modbus-mqtt-gateway) — 配置驱动的 Modbus TCP/RTU → MQTT 网关，内置 Modbus 模拟器和 MQTT broker
- [`ai-agent-workflow`](https://github.com/NiceGame/ai-agent-workflow) — 通用 AI Agent 工作流引擎，可读取本平台的实时遥测做巡检诊断

三个仓库可以串成一条完整链路：

```
Modbus 设备 → 网关 → MQTT / HTTP → AI Agent 诊断 → 巡检结论
```
