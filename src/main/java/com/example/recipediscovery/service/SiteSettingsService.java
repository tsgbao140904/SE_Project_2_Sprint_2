package com.example.recipediscovery.service;

import com.example.recipediscovery.model.SiteSettings;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SiteSettingsService {
    private final JdbcTemplate jdbc;

    public SiteSettingsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SiteSettings getSettings() {
        SiteSettings s = new SiteSettings();
        try {
            Map<String, String> values = jdbc.query("select setting_key, setting_value from site_settings",
                    rs -> {
                        java.util.Map<String, String> map = new java.util.HashMap<>();
                        while (rs.next()) {
                            map.put(rs.getString("setting_key"), rs.getString("setting_value"));
                        }
                        return map;
                    });
            s.setBannerTitle(values.getOrDefault("banner_title", s.getBannerTitle()));
            s.setBannerSubtitle(values.getOrDefault("banner_subtitle", s.getBannerSubtitle()));
            s.setBannerImageUrl(values.getOrDefault("banner_image_url", s.getBannerImageUrl()));
            s.setCircleBannerTitle(values.getOrDefault("circle_banner_title", s.getCircleBannerTitle()));
            s.setCircleBannerSubtitle(values.getOrDefault("circle_banner_subtitle", s.getCircleBannerSubtitle()));
            s.setLogoUrl(values.getOrDefault("logo_url", s.getLogoUrl()));
        } catch (Exception ignored) {
            return s;
        }
        return s;
    }

    public void update(SiteSettings settings) {
        ensureTable();
        upsert("banner_title", settings.getBannerTitle());
        upsert("banner_subtitle", settings.getBannerSubtitle());
        upsert("banner_image_url", settings.getBannerImageUrl());
        upsert("circle_banner_title", settings.getCircleBannerTitle());
        upsert("circle_banner_subtitle", settings.getCircleBannerSubtitle());
        upsert("logo_url", settings.getLogoUrl());
    }

    private void ensureTable() {
        jdbc.execute("""
            create table if not exists site_settings (
                setting_key varchar(100) primary key,
                setting_value text null,
                updated_at timestamp not null default current_timestamp on update current_timestamp
            ) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci
            """);
    }

    private void upsert(String key, String value) {
        jdbc.update("""
            insert into site_settings (setting_key, setting_value)
            values (?, ?)
            on duplicate key update setting_value = values(setting_value)
            """, key, value);
    }
}
