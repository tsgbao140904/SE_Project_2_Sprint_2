package com.example.recipediscovery.config;

import com.example.recipediscovery.model.SiteSettings;
import com.example.recipediscovery.service.SiteSettingsService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class SiteModelAdvice {
    private final SiteSettingsService siteSettingsService;

    public SiteModelAdvice(SiteSettingsService siteSettingsService) {
        this.siteSettingsService = siteSettingsService;
    }

    @ModelAttribute("siteSettings")
    public SiteSettings siteSettings() {
        return siteSettingsService.getSettings();
    }
}
