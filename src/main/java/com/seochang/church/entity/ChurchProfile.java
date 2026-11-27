package com.seochang.church.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 성당 소개 페이지(본당개요·우리 신부님·구역소개 안내문)의 단일 설정 행.
 * 항상 id = 1 인 한 행만 사용한다.
 */
@Entity
@Table(name = "church_profile", schema = "seochang_church_db")
public class ChurchProfile {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    // 본당개요
    @Column(name = "patron_saint", length = 100)
    private String patronSaint;

    @Column(length = 200)
    private String address;

    @Column(name = "founded_date", length = 50)
    private String foundedDate;

    @Column(name = "overview_intro", columnDefinition = "TEXT")
    private String overviewIntro;

    @Column(name = "overview_image_url", length = 500)
    private String overviewImageUrl;

    // 우리 신부님
    @Column(name = "priest_name", length = 100)
    private String priestName;

    @Column(name = "priest_feast_day", length = 50)
    private String priestFeastDay;

    @Column(name = "priest_message", columnDefinition = "TEXT")
    private String priestMessage;

    @Column(name = "priest_image_url", length = 500)
    private String priestImageUrl;

    // 구역소개
    @Column(name = "sector_intro", columnDefinition = "TEXT")
    private String sectorIntro;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPatronSaint() { return patronSaint; }
    public void setPatronSaint(String patronSaint) { this.patronSaint = patronSaint; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getFoundedDate() { return foundedDate; }
    public void setFoundedDate(String foundedDate) { this.foundedDate = foundedDate; }

    public String getOverviewIntro() { return overviewIntro; }
    public void setOverviewIntro(String overviewIntro) { this.overviewIntro = overviewIntro; }

    public String getOverviewImageUrl() { return overviewImageUrl; }
    public void setOverviewImageUrl(String overviewImageUrl) { this.overviewImageUrl = overviewImageUrl; }

    public String getPriestName() { return priestName; }
    public void setPriestName(String priestName) { this.priestName = priestName; }

    public String getPriestFeastDay() { return priestFeastDay; }
    public void setPriestFeastDay(String priestFeastDay) { this.priestFeastDay = priestFeastDay; }

    public String getPriestMessage() { return priestMessage; }
    public void setPriestMessage(String priestMessage) { this.priestMessage = priestMessage; }

    public String getPriestImageUrl() { return priestImageUrl; }
    public void setPriestImageUrl(String priestImageUrl) { this.priestImageUrl = priestImageUrl; }

    public String getSectorIntro() { return sectorIntro; }
    public void setSectorIntro(String sectorIntro) { this.sectorIntro = sectorIntro; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
