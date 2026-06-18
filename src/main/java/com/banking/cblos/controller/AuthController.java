package com.banking.cblos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Renders the login page (GET)
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
