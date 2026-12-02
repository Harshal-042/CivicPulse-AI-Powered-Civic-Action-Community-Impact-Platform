package com.civicpulse.department;

import jakarta.persistence.*;

@Entity
@Table(name = "jurisdictions")
public class Jurisdiction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(name = "center_lat", nullable = false)
    private double centerLat;

    @Column(name = "center_lng", nullable = false)
    private double centerLng;

    @Column(name = "radius_km", nullable = false)
    private double radiusKm;

    @Column(name = "min_lat", nullable = false)
    private double minLat;

    @Column(name = "max_lat", nullable = false)
    private double maxLat;

    @Column(name = "min_lng", nullable = false)
    private double minLng;

    @Column(name = "max_lng", nullable = false)
    private double maxLng;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getCenterLat() { return centerLat; }
    public double getCenterLng() { return centerLng; }
    public double getRadiusKm() { return radiusKm; }
    public double getMinLat() { return minLat; }
    public double getMaxLat() { return maxLat; }
    public double getMinLng() { return minLng; }
    public double getMaxLng() { return maxLng; }
    public String getDescription() { return description; }
    public boolean isDemo() { return demo; }
}
