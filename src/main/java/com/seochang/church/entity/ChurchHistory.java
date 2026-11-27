package com.seochang.church.entity;

import jakarta.persistence.*;

/** 본당연혁 한 줄 (예: 2015 · 새 성전 봉헌식). sortOrder 오름차순으로 표시한다. */
@Entity
@Table(name = "church_histories", schema = "seochang_church_db")
public class ChurchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_year", nullable = false, length = 20)
    private String eventYear;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public ChurchHistory() {
    }

    public ChurchHistory(String eventYear, String description, int sortOrder) {
        this.eventYear = eventYear;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }

    public String getEventYear() { return eventYear; }
    public void setEventYear(String eventYear) { this.eventYear = eventYear; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
