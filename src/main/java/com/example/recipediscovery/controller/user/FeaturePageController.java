package com.example.recipediscovery.controller.user;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves Thymeleaf page views for new features.
 * (REST APIs are in separate @RestController classes)
 */
@Controller
public class FeaturePageController {

    @GetMapping("/app/notifications")
    public String notificationsPage() {
        return "user/notifications";
    }

    @GetMapping("/app/nutrition")
    public String nutritionPage() {
        return "user/nutrition-tracking";
    }
}
