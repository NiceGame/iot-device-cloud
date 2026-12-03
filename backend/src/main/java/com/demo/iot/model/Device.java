package com.demo.iot.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 设备档案 + 最近一次上报的快照。
 * 生产环境应把"档案"和"最新状态"拆开（档案走 MySQL，状态走 Redis），
 * Demo 里合在一张表，减少依赖。
 */
@Entity
@Table(name = "devices")
public class Device {

    @Id
    public String id;

    public String name;

    /** SENSOR / COLD / METER / GATEWAY */
    public String type;

    public String location;

    public String firmware;

    public Instant createdAt;

    public Instant lastSeen;

    public Double temperature;
    public Double humidity;
    public Double voltage;
    public Integer rssi;

    public boolean online;
}
