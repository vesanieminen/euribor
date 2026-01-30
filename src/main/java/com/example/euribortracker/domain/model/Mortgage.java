package com.example.euribortracker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "mortgages")
public class Mortgage {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "mortgage_seq")
    @SequenceGenerator(name = "mortgage_seq", sequenceName = "mortgage_seq", allocationSize = 1)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @NotNull
    @DecimalMin(value = "1000.00", message = "Principal must be at least €1,000")
    @DecimalMax(value = "10000000.00", message = "Principal must not exceed €10,000,000")
    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal principal;

    @NotNull
    @Min(value = 1, message = "Term must be at least 1 year")
    @Max(value = 40, message = "Term must not exceed 40 years")
    @Column(nullable = false)
    private Integer termYears;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanType loanType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EuriborTenor tenor;

    @NotNull
    @DecimalMin(value = "0.000", message = "Margin cannot be negative")
    @DecimalMax(value = "10.000", message = "Margin must not exceed 10%")
    @Column(precision = 5, scale = 3, nullable = false)
    private BigDecimal margin;

    @NotNull
    @Column(nullable = false)
    private LocalDate startDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentFrequency paymentFrequency;

    @Min(value = 0, message = "Grace period cannot be negative")
    @Max(value = 24, message = "Grace period must not exceed 24 months")
    @Column(nullable = false)
    private Integer gracePeriod = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Mortgage() {
    }

    public Mortgage(String name, BigDecimal principal, Integer termYears, LoanType loanType,
                    EuriborTenor tenor, BigDecimal margin, LocalDate startDate,
                    PaymentFrequency paymentFrequency) {
        this.name = name;
        this.principal = principal;
        this.termYears = termYears;
        this.loanType = loanType;
        this.tenor = tenor;
        this.margin = margin;
        this.startDate = startDate;
        this.paymentFrequency = paymentFrequency;
        this.gracePeriod = 0;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be null or blank");
        }
        this.name = name;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public void setPrincipal(BigDecimal principal) {
        this.principal = principal;
    }

    public Integer getTermYears() {
        return termYears;
    }

    public void setTermYears(Integer termYears) {
        this.termYears = termYears;
    }

    public LoanType getLoanType() {
        return loanType;
    }

    public void setLoanType(LoanType loanType) {
        this.loanType = loanType;
    }

    public EuriborTenor getTenor() {
        return tenor;
    }

    public void setTenor(EuriborTenor tenor) {
        this.tenor = tenor;
    }

    public BigDecimal getMargin() {
        return margin;
    }

    public void setMargin(BigDecimal margin) {
        this.margin = margin;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public PaymentFrequency getPaymentFrequency() {
        return paymentFrequency;
    }

    public void setPaymentFrequency(PaymentFrequency paymentFrequency) {
        this.paymentFrequency = paymentFrequency;
    }

    public Integer getGracePeriod() {
        return gracePeriod;
    }

    public void setGracePeriod(Integer gracePeriod) {
        this.gracePeriod = gracePeriod != null ? gracePeriod : 0;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Mortgage mortgage = (Mortgage) o;
        return id != null && Objects.equals(id, mortgage.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Mortgage{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", principal=" + principal +
                ", termYears=" + termYears +
                ", loanType=" + loanType +
                ", tenor=" + tenor +
                ", margin=" + margin +
                '}';
    }
}
