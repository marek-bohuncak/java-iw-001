package com.example.fleet.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * An excavator (or any other heavy asset) tracked by the fleet service.
 * Used as API model, cache entry and persistence model.
 */
public class Asset implements Serializable {

    private Long id;

    @NotBlank
    private String serialNumber;

    @NotBlank
    private String model;

    @NotBlank
    private String manufacturer;

    @NotNull
    private AssetType assetType;

    private AssetStatus status;

    private Long siteId;

    @Positive
    private Double hourlyRate;

    private Double totalEngineHours = 0.0;

    private Integer serviceIntervalHours;

    private Integer version;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public void setStatus(AssetStatus status) {
        this.status = status;
    }

    public Long getSiteId() {
        return siteId;
    }

    public void setSiteId(Long siteId) {
        this.siteId = siteId;
    }

    public Double getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(Double hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public Double getTotalEngineHours() {
        return totalEngineHours;
    }

    public void setTotalEngineHours(Double totalEngineHours) {
        this.totalEngineHours = totalEngineHours;
    }

    public Integer getServiceIntervalHours() {
        return serviceIntervalHours;
    }

    public void setServiceIntervalHours(Integer serviceIntervalHours) {
        this.serviceIntervalHours = serviceIntervalHours;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Two assets are the same machine if they share the manufacturer serial number.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Asset other)) {
            return false;
        }
        return Objects.equals(serialNumber, other.serialNumber);
    }

    @Override
    public String toString() {
        return "Asset{id=" + id + ", serialNumber='" + serialNumber + "', model='" + model + "', status=" + status + "}";
    }
}
