package com.seochang.church.controller;

import com.seochang.church.dto.AboutRowsForm;
import com.seochang.church.service.ChurchProfileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/** 관리자 > 성당 소개 관리: 본당개요·연혁·신부님·구역 내용을 수정한다. (/admin/** 는 AdminInterceptor 가 보호) */
@Controller
@RequestMapping("/admin/about")
public class AdminAboutController {

    private static final Set<String> TABS = Set.of("overview", "history", "priest", "sector");

    private final ChurchProfileService churchProfileService;

    public AdminAboutController(ChurchProfileService churchProfileService) {
        this.churchProfileService = churchProfileService;
    }

    @ModelAttribute
    public void addAttributes(HttpServletRequest request, Model model) {
        model.addAttribute("requestURI", request.getRequestURI());
    }

    @GetMapping
    public String edit(@RequestParam(name = "tab", defaultValue = "overview") String tab, Model model) {
        model.addAttribute("activeTab", TABS.contains(tab) ? tab : "overview");
        model.addAttribute("profile", churchProfileService.getProfile());
        model.addAttribute("histories", churchProfileService.getHistories());
        model.addAttribute("sectors", churchProfileService.getSectors());
        return "admin/about";
    }

    @PostMapping("/overview")
    public String saveOverview(@RequestParam(required = false) String patronSaint,
                               @RequestParam(required = false) String address,
                               @RequestParam(required = false) String foundedDate,
                               @RequestParam(required = false) String overviewIntro,
                               @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
                               @RequestParam(name = "removeImage", defaultValue = "false") boolean removeImage,
                               RedirectAttributes redirect) {
        return run("overview", redirect, () -> churchProfileService.updateOverview(
                patronSaint, address, foundedDate, overviewIntro, imageFile, removeImage));
    }

    @PostMapping("/priest")
    public String savePriest(@RequestParam(required = false) String priestName,
                             @RequestParam(required = false) String priestFeastDay,
                             @RequestParam(required = false) String priestMessage,
                             @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
                             @RequestParam(name = "removeImage", defaultValue = "false") boolean removeImage,
                             RedirectAttributes redirect) {
        return run("priest", redirect, () -> churchProfileService.updatePriest(
                priestName, priestFeastDay, priestMessage, imageFile, removeImage));
    }

    @PostMapping("/history")
    public String saveHistory(@ModelAttribute AboutRowsForm form, RedirectAttributes redirect) {
        return run("history", redirect, () -> churchProfileService.replaceHistories(form));
    }

    @PostMapping("/sector")
    public String saveSector(@ModelAttribute AboutRowsForm form, RedirectAttributes redirect) {
        return run("sector", redirect, () -> churchProfileService.replaceSectors(form));
    }

    /** 저장을 실행하고 결과 메시지와 함께 같은 탭으로 돌아간다. 입력 오류는 화면에 안내한다. */
    private String run(String tab, RedirectAttributes redirect, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", "저장되었습니다. 성당 소개 페이지에 바로 반영됩니다.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("errorMessage", e.getMessage());
        } catch (ResponseStatusException e) {
            redirect.addFlashAttribute("errorMessage", e.getReason());
        }
        return "redirect:/admin/about?tab=" + tab;
    }
}
