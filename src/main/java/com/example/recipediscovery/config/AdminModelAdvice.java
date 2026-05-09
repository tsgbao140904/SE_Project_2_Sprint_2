package com.example.recipediscovery.config;

import com.example.recipediscovery.service.ReportService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Automatically injects shared model attributes into all admin controllers.
 * This eliminates the need to add pendingReports manually in every admin controller.
 */
@ControllerAdvice(basePackages = "com.example.recipediscovery.controller.admin")
public class AdminModelAdvice {

    private final ReportService reportService;

    public AdminModelAdvice(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Injects the count of pending reports into every admin page model.
     * Used by admin-navbar.html fragment to show the badge on "Báo cáo vi phạm".
     */
    @ModelAttribute("pendingReports")
    public long pendingReports(HttpServletRequest request) {
        try {
            return reportService.countPending();
        } catch (Exception e) {
            return 0L;
        }
    }
}
