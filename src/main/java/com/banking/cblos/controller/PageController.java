package com.banking.cblos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/loans")
    public String loans() {
        return "loans";
    }

    @GetMapping("/evaluate")
    public String evaluate() {
        return "evaluate";
    }

    @GetMapping("/approve")
    public String approve() {
        return "approve";
    }

    @GetMapping("/documents")
    public String documents() {
        return "documents";
    }

    @GetMapping("/disburse")
    public String disburse() {
        return "disburse";
    }

    @GetMapping("/reports")
    public String reports() {
        return "reports";
    }
}
