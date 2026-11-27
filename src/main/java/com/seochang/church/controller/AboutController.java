package com.seochang.church.controller;

import com.seochang.church.service.ChurchProfileService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AboutController {

    private final ChurchProfileService churchProfileService;

    public AboutController(ChurchProfileService churchProfileService) {
        this.churchProfileService = churchProfileService;
    }

    @GetMapping("/about")
    public String about(@RequestParam(name = "tab", defaultValue = "overview") String tab, Model model) {
        model.addAttribute("currentMenu", "about");
        model.addAttribute("activeTab", tab);
        model.addAttribute("profile", churchProfileService.getProfile());
        model.addAttribute("histories", churchProfileService.getHistories());
        model.addAttribute("sectors", churchProfileService.getSectors());
        return "about";
    }
}
