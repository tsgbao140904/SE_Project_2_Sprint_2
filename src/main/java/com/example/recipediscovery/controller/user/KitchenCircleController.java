package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.service.KitchenCircleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class KitchenCircleController {

    private final KitchenCircleService kitchenCircleService;

    public KitchenCircleController(KitchenCircleService kitchenCircleService) {
        this.kitchenCircleService = kitchenCircleService;
    }

    @PostMapping("/app/community/circles")
    public String createCircle(@RequestParam String name,
                               @RequestParam(required = false) String description,
                               HttpSession session,
                               RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            kitchenCircleService.createCircle(su.getId(), name, description);
            redirect.addFlashAttribute("success", "Đã tạo Vòng Bếp.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/community";
    }

    @PostMapping("/app/community/circles/{id}/members")
    public String addMember(@PathVariable Long id,
                            @RequestParam String email,
                            HttpSession session,
                            RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            kitchenCircleService.addMemberByEmail(su.getId(), id, email);
            redirect.addFlashAttribute("success", "Đã gửi lời mời. Người nhận cần accept trước khi vào Vòng Bếp.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/community";
    }

    @GetMapping("/app/community/invite/{token}")
    public String joinByInviteLink(@PathVariable String token,
                                   HttpSession session,
                                   RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            kitchenCircleService.requestJoinByToken(su.getId(), token);
            redirect.addFlashAttribute("success", "Đã gửi yêu cầu tham gia. Vui lòng chờ chủ Vòng Bếp duyệt.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/community";
    }

    @PostMapping("/app/community/circles/{id}/invite/respond")
    public String respondInvite(@PathVariable Long id,
                                @RequestParam String action,
                                HttpSession session,
                                RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            kitchenCircleService.respondToEmailInvite(su.getId(), id, "accept".equalsIgnoreCase(action));
            redirect.addFlashAttribute("success", "Đã cập nhật lời mời Vòng Bếp.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/community";
    }

    @PostMapping("/app/community/circles/{circleId}/requests/{memberId}")
    public String reviewJoinRequest(@PathVariable Long circleId,
                                    @PathVariable Long memberId,
                                    @RequestParam String action,
                                    HttpSession session,
                                    RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            kitchenCircleService.reviewJoinRequest(su.getId(), circleId, memberId, "approve".equalsIgnoreCase(action));
            redirect.addFlashAttribute("success", "Đã xử lý yêu cầu tham gia.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/community/circles/" + circleId;
    }
}
