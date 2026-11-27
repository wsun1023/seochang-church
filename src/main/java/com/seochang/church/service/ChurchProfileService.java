package com.seochang.church.service;

import com.seochang.church.dto.AboutRowsForm;
import com.seochang.church.entity.ChurchHistory;
import com.seochang.church.entity.ChurchProfile;
import com.seochang.church.entity.ChurchSector;
import com.seochang.church.repository.ChurchHistoryRepository;
import com.seochang.church.repository.ChurchProfileRepository;
import com.seochang.church.repository.ChurchSectorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 성당 소개 페이지 내용(본당개요·연혁·신부님·구역)을 읽고 관리자 수정 내용을 저장한다. */
@Service
public class ChurchProfileService {

    static final int MAX_ROWS = 100;
    private static final String UPLOAD_PREFIX = "/uploads/";

    private final ChurchProfileRepository profileRepository;
    private final ChurchHistoryRepository historyRepository;
    private final ChurchSectorRepository sectorRepository;
    private final FileStorageService fileStorageService;

    public ChurchProfileService(ChurchProfileRepository profileRepository,
                                ChurchHistoryRepository historyRepository,
                                ChurchSectorRepository sectorRepository,
                                FileStorageService fileStorageService) {
        this.profileRepository = profileRepository;
        this.historyRepository = historyRepository;
        this.sectorRepository = sectorRepository;
        this.fileStorageService = fileStorageService;
    }

    // ---------- 조회 ----------

    @Transactional(readOnly = true)
    public ChurchProfile getProfile() {
        return profileRepository.findById(ChurchProfile.SINGLETON_ID).orElseGet(ChurchProfileService::defaultProfile);
    }

    @Transactional(readOnly = true)
    public List<ChurchHistory> getHistories() {
        return historyRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<ChurchSector> getSectors() {
        return sectorRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    // ---------- 저장 ----------

    @Transactional
    public void updateOverview(String patronSaint, String address, String foundedDate, String intro,
                               MultipartFile image, boolean removeImage) {
        ChurchProfile profile = loadForUpdate();
        profile.setPatronSaint(text(patronSaint, 100, "주보성인"));
        profile.setAddress(text(address, 200, "본당 주소"));
        profile.setFoundedDate(text(foundedDate, 50, "설립일"));
        profile.setOverviewIntro(text(intro, 3000, "본당 소개글"));
        profile.setOverviewImageUrl(replaceImage(profile.getOverviewImageUrl(), image, removeImage));
        save(profile);
    }

    @Transactional
    public void updatePriest(String name, String feastDay, String message,
                             MultipartFile image, boolean removeImage) {
        ChurchProfile profile = loadForUpdate();
        profile.setPriestName(text(name, 100, "신부님 성함"));
        profile.setPriestFeastDay(text(feastDay, 50, "영명축일"));
        profile.setPriestMessage(text(message, 3000, "인사말"));
        profile.setPriestImageUrl(replaceImage(profile.getPriestImageUrl(), image, removeImage));
        save(profile);
    }

    /** 연혁 목록을 화면에서 보낸 순서 그대로 통째로 바꾼다. 연도·내용이 모두 빈 줄은 무시한다. */
    @Transactional
    public void replaceHistories(AboutRowsForm form) {
        List<ChurchHistory> histories = new ArrayList<>();
        for (AboutRowsForm.Row row : nonBlankRows(form)) {
            String year = text(row.getTitle(), 20, "연도");
            String description = text(row.getDescription(), 300, "연혁 내용");
            if (year == null || description == null) {
                throw new IllegalArgumentException("연혁의 연도와 내용을 모두 입력해 주세요.");
            }
            histories.add(new ChurchHistory(year, description, histories.size()));
        }
        historyRepository.deleteAllInBatch();
        historyRepository.saveAll(histories);
    }

    /** 구역 안내문과 구역 목록을 화면에서 보낸 순서 그대로 통째로 바꾼다. */
    @Transactional
    public void replaceSectors(AboutRowsForm form) {
        ChurchProfile profile = loadForUpdate();
        profile.setSectorIntro(text(form.getIntro(), 1000, "구역 안내문"));
        save(profile);

        List<ChurchSector> sectors = new ArrayList<>();
        for (AboutRowsForm.Row row : nonBlankRows(form)) {
            String name = text(row.getTitle(), 50, "구역 이름");
            if (name == null) {
                throw new IllegalArgumentException("구역 이름을 입력해 주세요.");
            }
            sectors.add(new ChurchSector(name, text(row.getDescription(), 500, "구역 설명"), sectors.size()));
        }
        sectorRepository.deleteAllInBatch();
        sectorRepository.saveAll(sectors);
    }

    // ---------- 최초 실행 시 기본값 ----------

    /** 저장된 내용이 하나도 없을 때(최초 실행) 기존 하드코딩 문구를 기본값으로 넣는다. */
    @Transactional
    public void seedDefaultsIfEmpty() {
        if (profileRepository.existsById(ChurchProfile.SINGLETON_ID)) {
            return;
        }
        profileRepository.save(defaultProfile());
        if (historyRepository.count() == 0) {
            historyRepository.saveAll(List.of(
                    new ChurchHistory("2026", "새로운 성당 홈페이지 오픈", 0),
                    new ChurchHistory("2026", "본당 설립 20주년", 1),
                    new ChurchHistory("2015", "새 성전 봉헌식", 2),
                    new ChurchHistory("2006", "서창동성당 본당 신설 및 초대 주임신부 부임", 3)));
        }
        if (sectorRepository.count() == 0) {
            List<ChurchSector> sectors = new ArrayList<>();
            for (int i = 1; i <= 9; i++) {
                sectors.add(new ChurchSector(i + "구역", null, i - 1));
            }
            sectorRepository.saveAll(sectors);
        }
    }

    static ChurchProfile defaultProfile() {
        ChurchProfile profile = new ChurchProfile();
        profile.setPatronSaint("노동자의 성 요셉");
        profile.setAddress("인천광역시 남동구 장아산로199번길 16");
        profile.setFoundedDate("2006년 12월 4일");
        profile.setPriestName("지병찬 요한크리소스토모 주임신부님");
        profile.setPriestFeastDay("9월 13일");
        profile.setPriestMessage("""
                "항상 기뻐하십시오. 끊임없이 기도하십시오. 모든 일에 감사하십시오.
                이것이 그리스도 예수님 안에서 여러분에게 바라시는 하느님의 뜻입니다." (1테살 5, 16-18)

                서창동성당 교우 여러분 반갑습니다.
                주님의 은총과 평화가 여러분의 가정에 늘 함께하시기를 기도합니다.""");
        profile.setSectorIntro("서창동성당은 교우들이 서로 친교를 나누고 신앙생활을 함께할 수 있도록 구역/반 모임을 운영하고 있습니다.");
        return profile;
    }

    // ---------- 내부 도우미 ----------

    private ChurchProfile loadForUpdate() {
        return profileRepository.findById(ChurchProfile.SINGLETON_ID).orElseGet(ChurchProfileService::defaultProfile);
    }

    private void save(ChurchProfile profile) {
        profile.setUpdatedAt(LocalDateTime.now());
        profileRepository.save(profile);
    }

    private static List<AboutRowsForm.Row> nonBlankRows(AboutRowsForm form) {
        List<AboutRowsForm.Row> rows = form.getRows() == null ? List.of() : form.getRows().stream()
                .filter(row -> row != null && !(isBlank(row.getTitle()) && isBlank(row.getDescription())))
                .toList();
        if (rows.size() > MAX_ROWS) {
            throw new IllegalArgumentException("항목은 최대 " + MAX_ROWS + "개까지 등록할 수 있습니다.");
        }
        return rows;
    }

    /** 앞뒤 공백을 없애고, 빈 값은 null 로, 너무 길면 오류로 처리한다. */
    private static String text(String value, int maxLength, String label) {
        if (isBlank(value)) {
            return null;
        }
        String trimmed = value.strip().replace("\r\n", "\n");
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(label + "은(는) " + maxLength + "자 이하로 입력해 주세요.");
        }
        return trimmed;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** 새 사진이 올라오면 교체, 삭제를 체크하면 비우고, 둘 다 아니면 기존 사진을 유지한다. */
    private String replaceImage(String currentUrl, MultipartFile image, boolean removeImage) {
        boolean hasNewImage = image != null && !image.isEmpty();
        if (!hasNewImage && !removeImage) {
            return currentUrl;
        }
        if (currentUrl != null && currentUrl.startsWith(UPLOAD_PREFIX)) {
            fileStorageService.deleteFile(currentUrl.substring(UPLOAD_PREFIX.length()));
        }
        if (!hasNewImage) {
            return null;
        }
        String savedPath = fileStorageService.store(image, "about");
        return UPLOAD_PREFIX + savedPath.replace("\\", "/");
    }
}
