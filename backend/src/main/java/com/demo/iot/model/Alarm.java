package com.demo.iot.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "alarms")
public class Alarm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String deviceId;
    public String deviceName;

    public Instant ts;

    /** CRITICAL / WARNING */
    public String severity;

    /** 规则编码，例如 HIGH_TEMPERATURE */
    public String rule;

    public String message;

    /** VALUE 是 H2/PostgreSQL 保留字，必须换列名 */
    @Column(name = "metric_value")
    public double value;

    /** OPEN / ACKED */
    public String status;
}
