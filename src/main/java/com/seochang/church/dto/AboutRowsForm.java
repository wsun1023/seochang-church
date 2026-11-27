package com.seochang.church.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 관리자 화면에서 연혁/구역 목록을 한 번에 저장할 때 쓰는 폼.
 * 입력 이름은 rows[0].title, rows[0].description 처럼 인덱스로 보낸다.
 * (단일 값일 때 쉼표로 쪼개지는 @RequestParam List 바인딩 문제를 피하기 위함)
 */
public class AboutRowsForm {

    private String intro;
    private List<Row> rows = new ArrayList<>();

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public List<Row> getRows() { return rows; }
    public void setRows(List<Row> rows) { this.rows = rows; }

    public static class Row {
        private String title;
        private String description;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
