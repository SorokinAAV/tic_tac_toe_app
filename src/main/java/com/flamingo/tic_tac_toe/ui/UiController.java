package com.flamingo.tic_tac_toe.ui;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the single-page UI from {@code src/main/resources/static/index.html}.
 * Spring Boot's static resource handler serves CSS and JS automatically.
 */
@Controller
public class UiController {

    @GetMapping("/")
    public String index() {
        return "forward:/index.html";
    }
}

