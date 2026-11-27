package com.seochang.church;

import com.seochang.church.entity.ChurchHistory;
import com.seochang.church.entity.ChurchProfile;
import com.seochang.church.entity.ChurchSector;
import com.seochang.church.entity.User;
import com.seochang.church.repository.ChurchHistoryRepository;
import com.seochang.church.repository.ChurchProfileRepository;
import com.seochang.church.repository.ChurchSectorRepository;
import com.seochang.church.repository.UserRepository;
import com.seochang.church.service.FileStorageService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SeochangChurchApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:about;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS seochang_church_db",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
@Transactional
class AboutAdminIntegrationTests {

    private static final String TOKEN = "about-token";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ChurchProfileRepository profiles;
    @Autowired ChurchHistoryRepository histories;
    @Autowired ChurchSectorRepository sectors;
    @Autowired EntityManager em;
    @MockBean FileStorageService storage;

    private MockHttpSession session(String role) {
        User user = new User("about-" + role, "unused", "about-" + role, null, null, role);
        user.setApproved(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginUser", users.saveAndFlush(user));
        session.setAttribute("csrfToken", TOKEN);
        return session;
    }

    @Test
    void firstStartupSeedsTheFormerlyHardCodedContent() throws Exception {
        assertThat(profiles.findById(ChurchProfile.SINGLETON_ID)).get()
                .extracting(ChurchProfile::getPatronSaint).isEqualTo("노동자의 성 요셉");
        assertThat(histories.findAllByOrderBySortOrderAscIdAsc()).hasSize(4);
        assertThat(sectors.findAllByOrderBySortOrderAscIdAsc()).extracting(ChurchSector::getName)
                .startsWith("1구역", "2구역").hasSize(9);

        mvc.perform(get("/about").param("tab", "priest"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("지병찬 요한크리소스토모 주임신부님")))
                .andExpect(content().string(containsString("영명축일: 9월 13일")));
    }

    @Test
    void nonAdminCannotOpenOrSaveTheEditor() throws Exception {
        MockHttpSession member = session("USER");
        mvc.perform(get("/admin/about").session(member))
                .andExpect(redirectedUrl("/?error=admin-only"));
        mvc.perform(post("/admin/about/overview").session(member).param("_csrf", TOKEN).param("patronSaint", "바뀜"))
                .andExpect(redirectedUrl("/?error=admin-only"));
        em.flush(); em.clear();
        assertThat(profiles.findById(ChurchProfile.SINGLETON_ID).orElseThrow().getPatronSaint()).isEqualTo("노동자의 성 요셉");
    }

    @Test
    void adminEditorRendersEveryTab() throws Exception {
        MockHttpSession admin = session("ADMIN");
        for (String tab : new String[]{"overview", "history", "priest", "sector"}) {
            mvc.perform(get("/admin/about").param("tab", tab).session(admin))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("성당 소개 관리")));
        }
    }

    @Test
    void historyIsReplacedInSubmittedOrderKeepingCommasAndSkippingBlankRows() throws Exception {
        mvc.perform(post("/admin/about/history").session(session("ADMIN")).param("_csrf", TOKEN)
                        .param("rows[0].title", "2020").param("rows[0].description", "성전 리모델링, 축복식")
                        .param("rows[1].title", "").param("rows[1].description", "  ")
                        .param("rows[2].title", "2006").param("rows[2].description", "본당 설립"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/about?tab=history"))
                .andExpect(flash().attributeExists("successMessage"));
        em.flush(); em.clear();

        assertThat(histories.findAllByOrderBySortOrderAscIdAsc())
                .extracting(ChurchHistory::getEventYear, ChurchHistory::getDescription)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("2020", "성전 리모델링, 축복식"),
                        org.assertj.core.groups.Tuple.tuple("2006", "본당 설립"));

        mvc.perform(get("/about").param("tab", "history"))
                .andExpect(content().string(containsString("성전 리모델링, 축복식")))
                .andExpect(content().string(not(containsString("새 성전 봉헌식"))));
    }

    @Test
    void sectorWithoutNameIsRejectedAndNothingChanges() throws Exception {
        mvc.perform(post("/admin/about/sector").session(session("ADMIN")).param("_csrf", TOKEN)
                        .param("intro", "새 안내문")
                        .param("rows[0].title", "").param("rows[0].description", "이름 없는 구역"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", "구역 이름을 입력해 주세요."));
        em.flush(); em.clear();

        assertThat(sectors.findAllByOrderBySortOrderAscIdAsc()).hasSize(9);
    }

    @Test
    void sectorsAndIntroAreSavedAndShownPublicly() throws Exception {
        mvc.perform(post("/admin/about/sector").session(session("ADMIN")).param("_csrf", TOKEN)
                        .param("intro", "구역 모임 안내\n둘째 줄")
                        .param("rows[0].title", "가브리엘구역").param("rows[0].description", "서창2지구 일대"))
                .andExpect(flash().attributeExists("successMessage"));
        em.flush(); em.clear();

        mvc.perform(get("/about").param("tab", "sector"))
                .andExpect(content().string(containsString("가브리엘구역")))
                .andExpect(content().string(containsString("서창2지구 일대")))
                .andExpect(content().string(not(containsString(">9구역<"))));
    }

    @Test
    void priestPhotoIsStoredUnderAboutAndCanBeRemoved() throws Exception {
        when(storage.store(any(), eq("about"))).thenReturn("about/img/priest.jpg");
        MockHttpSession admin = session("ADMIN");
        MockMultipartFile photo = new MockMultipartFile("imageFile", "priest.png", "image/png", new byte[]{1});

        mvc.perform(multipart("/admin/about/priest").file(photo).session(admin).param("_csrf", TOKEN)
                        .param("priestName", "홍길동 바오로 주임신부님").param("priestFeastDay", "6월 29일")
                        .param("priestMessage", "첫 줄\n둘째 줄"))
                .andExpect(flash().attributeExists("successMessage"));
        em.flush(); em.clear();

        ChurchProfile saved = profiles.findById(ChurchProfile.SINGLETON_ID).orElseThrow();
        assertThat(saved.getPriestImageUrl()).isEqualTo("/uploads/about/img/priest.jpg");
        assertThat(saved.getPriestMessage()).isEqualTo("첫 줄\n둘째 줄");
        mvc.perform(get("/about").param("tab", "priest"))
                .andExpect(content().string(containsString("/uploads/about/img/priest.jpg")))
                .andExpect(content().string(containsString("홍길동 바오로 주임신부님")));

        mvc.perform(multipart("/admin/about/priest").session(admin).param("_csrf", TOKEN)
                        .param("priestName", "홍길동 바오로 주임신부님").param("removeImage", "true"))
                .andExpect(flash().attributeExists("successMessage"));
        em.flush(); em.clear();

        verify(storage).deleteFile("about/img/priest.jpg");
        assertThat(profiles.findById(ChurchProfile.SINGLETON_ID).orElseThrow().getPriestImageUrl()).isNull();
    }

    @Test
    void tooLongValueIsRejectedWithAMessage() throws Exception {
        mvc.perform(post("/admin/about/overview").session(session("ADMIN")).param("_csrf", TOKEN)
                        .param("patronSaint", "가".repeat(101)))
                .andExpect(flash().attribute("errorMessage", "주보성인은(는) 100자 이하로 입력해 주세요."));
        verify(storage, never()).store(any(), any());
    }
}
