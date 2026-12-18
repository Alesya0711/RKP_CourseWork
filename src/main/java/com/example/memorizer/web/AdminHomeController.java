package com.example.memorizer.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Главная страница раздела администратора. */
@Controller
public class AdminHomeController {

    @GetMapping("/admin")
    public String home() {
        return "admin-home";
    }
}
