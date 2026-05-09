package com.example.recipediscovery.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null && uri.endsWith("/favicon.ico")) {
            return ResponseEntity.noContent().build();
        }
        logger.debug("Static resource not found: {}", ex.getResourcePath());
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public String handleIllegalArg(IllegalArgumentException e,
                                   HttpServletRequest request,
                                   RedirectAttributes redirect) {
        logger.warn("IllegalArgumentException: {}", e.getMessage());
        redirect.addFlashAttribute("error", e.getMessage());
        return isAdminRequest(request) ? "redirect:/admin/dashboard" : "redirect:/app/home";
    }

    @ExceptionHandler(IllegalStateException.class)
    public String handleIllegalState(IllegalStateException e,
                                     HttpServletRequest request,
                                     RedirectAttributes redirect) {
        logger.warn("IllegalStateException: {}", e.getMessage());
        redirect.addFlashAttribute("error", e.getMessage());
        return isAdminRequest(request) ? "redirect:/admin/dashboard" : "redirect:/app/home";
    }

    @ExceptionHandler(Exception.class)
    public String handleGeneral(Exception e,
                                HttpServletRequest request,
                                RedirectAttributes redirect) {
        logger.error("Unhandled exception: ", e);
        redirect.addFlashAttribute("error", "Đã xảy ra lỗi: " + e.getMessage());
        return isAdminRequest(request) ? "redirect:/admin/dashboard" : "redirect:/app/home";
    }

    /** Helper: determine if current request is in /admin context */
    private boolean isAdminRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/admin");
    }
}
