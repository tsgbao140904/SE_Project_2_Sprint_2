package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.Notification;
import com.example.recipediscovery.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/app/api/notifications")
public class NotificationController {

    private final NotificationService notifService;

    public NotificationController(NotificationService notifService) {
        this.notifService = notifService;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size,
                                    HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("notifications", List.of(), "total", 0);

        Page<Notification> p = notifService.getByUser(su.getId(), page, size);
        List<Map<String, Object>> items = p.getContent().stream().map(n -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", n.getId()); m.put("type", n.getType()); m.put("title", n.getTitle());
            m.put("message", n.getMessage()); m.put("isRead", n.getIsRead());
            m.put("referenceType", n.getReferenceType()); m.put("referenceId", n.getReferenceId());
            m.put("createdAt", n.getCreatedAt());
            return m;
        }).toList();

        return Map.of("notifications", items, "total", p.getTotalElements(),
                "currentPage", page, "totalPages", p.getTotalPages());
    }

    @GetMapping("/unread-count")
    public Map<String, Object> unreadCount(HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("count", 0);
        return Map.of("count", notifService.countUnread(su.getId()));
    }

    @PostMapping("/{id}/read")
    public Map<String, Object> markRead(@PathVariable Long id, HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("success", false);
        try {
            notifService.markAsRead(id, su.getId());
            return Map.of("success", true);
        } catch (Exception e) {
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    @PostMapping("/read-all")
    public Map<String, Object> markAllRead(HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("success", false);
        int count = notifService.markAllAsRead(su.getId());
        return Map.of("success", true, "count", count);
    }
}
