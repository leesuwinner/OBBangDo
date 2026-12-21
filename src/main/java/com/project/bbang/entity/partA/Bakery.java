package com.project.bbang.entity.partA;

import jakarta.persistence.*;


@Entity
@Table(name = "Bakery")

public class Bakery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "Serial_no", nullable = false, unique = true, length = 50)
    private String serialNo;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 50)
    private String ownerName;

    @Column(nullable = false, length = 500)
    private String region;

    @Column(length = 500)
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    protected Bakery() {
    }

    public Bakery(String serialNo, String name, String ownerName, String region, String description, String imageUrl) {

        this.serialNo = serialNo;
        this.name = name;
        this.ownerName = ownerName;
        this.region = region;
        this.description = description;
        this.imageUrl = imageUrl;
        this.active = true;

    }

    public Long getId() {
        return id;
    }

    public String getSerialNo() {
        return serialNo;
    }

    public String getName() {
        return name;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getRegion() {
        return region;
    }

    public String getDescription() {
        return description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isActive() {
        return active;
    }


    public void update(String name, String ownerName, String region,
                       String description, String imageUrl) {
        this.name = name;
        this.ownerName = ownerName;
        this.region = region;
        this.description = description;
        this.imageUrl = imageUrl;
    }
}




