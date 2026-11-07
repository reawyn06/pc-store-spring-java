package com.example.website_maytinh.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BuildPcController {

    @GetMapping("/build-pc")
    public String buildPcPage(Model model) {
        model.addAttribute("title", "Build PC - Xây Dựng Cấu Hình");
        return "web/build-pc";
    }
}