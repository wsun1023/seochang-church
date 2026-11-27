package com.seochang.church.entity;

import jakarta.persistence.*;

/** 구역소개 카드 하나 (예: 1구역 · 담당 지역 안내). sortOrder 오름차순으로 표시한다. */
@Entity
@Table(name = "church_sectors", schema = "seochang_church_db")
public class ChurchSector {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public ChurchSector() {
    }

    public ChurchSector(String name, String description, int sortOrder) {
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
