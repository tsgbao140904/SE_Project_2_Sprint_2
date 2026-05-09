package com.example.recipediscovery.controller.admin;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.*;
import com.example.recipediscovery.service.BulkEmailService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/bulk-email")
public class AdminBulkEmailController {

    private final BulkEmailService bulkEmailService;

    public AdminBulkEmailController(BulkEmailService bulkEmailService) {
        this.bulkEmailService = bulkEmailService;
    }

    // ========== CAMPAIGNS ==========

    @GetMapping
    public String list(Model model) {
        model.addAttribute("campaigns", bulkEmailService.getAllCampaigns());
        model.addAttribute("activePage", "bulk-email");
        return "admin/bulk-email/list";
    }

    @GetMapping("/compose")
    public String composeForm(Model model) {
        model.addAttribute("templates", bulkEmailService.getAllTemplates());
        return "admin/bulk-email/compose";
    }

    @PostMapping("/preview-recipients")
    @ResponseBody
    public Map<String, Object> previewRecipients(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer inactiveDays) {
        List<User> users = bulkEmailService.filterUsers(role, status, inactiveDays);
        List<Map<String, String>> sample = users.stream().limit(5)
                .map(u -> Map.of("name", u.getFullName(), "email", u.getEmail()))
                .toList();
        return Map.of("count", users.size(), "sample", sample);
    }

    @PostMapping("/create")
    public String create(@RequestParam String subject, @RequestParam String body,
                         @RequestParam(required = false) Long templateId,
                         @RequestParam(required = false) String filterRole,
                         @RequestParam(required = false) String filterStatus,
                         @RequestParam(required = false) Integer filterInactiveDays,
                         HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        try {
            List<User> recipients = bulkEmailService.filterUsers(filterRole, filterStatus, filterInactiveDays);
            if (recipients.isEmpty()) {
                redirect.addFlashAttribute("error", "Không có người nhận nào phù hợp!");
                return "redirect:/admin/bulk-email/compose";
            }
            String filterJson = "{\"role\":\"" + (filterRole != null ? filterRole : "") +
                    "\",\"status\":\"" + (filterStatus != null ? filterStatus : "") +
                    "\",\"inactiveDays\":" + (filterInactiveDays != null ? filterInactiveDays : "null") + "}";
            BulkEmailCampaign c = bulkEmailService.createCampaign(subject, body, filterJson, templateId, su.getId(), recipients);
            redirect.addFlashAttribute("success", "Đã tạo campaign với " + recipients.size() + " người nhận!");
            return "redirect:/admin/bulk-email/" + c.getId();
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/bulk-email/compose";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("campaign", bulkEmailService.getCampaignById(id));
        return "admin/bulk-email/detail";
    }

    @PostMapping("/{id}/send")
    public String send(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            bulkEmailService.startCampaign(id);
            redirect.addFlashAttribute("success", "Đã bắt đầu gửi email!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bulk-email/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            bulkEmailService.cancelCampaign(id);
            redirect.addFlashAttribute("success", "Đã hủy campaign!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bulk-email/" + id;
    }

    // ========== TEMPLATES ==========

    @GetMapping("/templates")
    public String templateList(Model model) {
        model.addAttribute("templates", bulkEmailService.getAllTemplates());
        return "admin/bulk-email/templates";
    }

    @PostMapping("/templates/create")
    public String createTemplate(@RequestParam String name, @RequestParam String subject,
                                 @RequestParam String body, HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        try {
            bulkEmailService.createTemplate(name, subject, body, su != null ? su.getId() : null);
            redirect.addFlashAttribute("success", "Đã tạo template!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bulk-email/templates";
    }

    @PostMapping("/templates/{id}/edit")
    public String updateTemplate(@PathVariable Long id, @RequestParam String name,
                                 @RequestParam String subject, @RequestParam String body,
                                 RedirectAttributes redirect) {
        try {
            bulkEmailService.updateTemplate(id, name, subject, body);
            redirect.addFlashAttribute("success", "Đã cập nhật template!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bulk-email/templates";
    }

    @PostMapping("/templates/{id}/delete")
    public String deleteTemplate(@PathVariable Long id, RedirectAttributes redirect) {
        bulkEmailService.deleteTemplate(id);
        redirect.addFlashAttribute("success", "Đã xóa template!");
        return "redirect:/admin/bulk-email/templates";
    }
}
