package com.example.euribortracker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "euribor_rates",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tenor", "date"}),
        indexes = {
                @Index(name = "idx_euribor_rate_tenor_date", columnList = "tenor, date DESC"),
                @Index(name = "idx_euribor_rate_date", columnList = "date DESC")
        })
public class EuriborRate {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "euribor_rate_seq")
    @SequenceGenerator(name = "euribor_rate_seq", sequenceName = "euribor_rate_seq", allocationSize = 1)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EuriborTenor tenor;

    @Column(precision = 10, scale = 6, nullable = false)
    private BigDecimal rate;

    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 50)
    private String source;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected EuriborRate() {
    }

    public EuriborRate(EuriborTenor tenor, BigDecimal rate, LocalDate date) {
        this.tenor = tenor;
        this.rate = rate;
        this.date = date;
        this.source = "ECB";
    }

    public EuriborRate(EuriborTenor tenor, BigDecimal rate, LocalDate date, String source) {
        this.tenor = tenor;
        this.rate = rate;
        this.date = date;
        this.source = source;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public EuriborTenor getTenor() {
        return tenor;
    }

    public void setTenor(EuriborTenor tenor) {
        this.tenor = tenor;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EuriborRate that = (EuriborRate) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "EuriborRate{" +
                "id=" + id +
                ", tenor=" + tenor +
                ", rate=" + rate +
                ", date=" + date +
                '}';
    }
}
