package com.example.fleet.domain;

public class Site {

    private Long id;
    private String name;
    private String region;
    private String timezone;
    private Integer maxAssets;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public Integer getMaxAssets() {
        return maxAssets;
    }

    public void setMaxAssets(Integer maxAssets) {
        this.maxAssets = maxAssets;
    }
}
