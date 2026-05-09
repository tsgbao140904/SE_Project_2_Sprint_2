package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.model.RecipeReview;
import com.example.recipediscovery.model.RecipeTag;
import com.example.recipediscovery.model.User;
import com.example.recipediscovery.repository.RecipeRepository;
import com.example.recipediscovery.repository.RecipeTagRepository;
import com.example.recipediscovery.repository.UserRepository;
import com.example.recipediscovery.service.KitchenCircleService;
import com.example.recipediscovery.service.RecipeReviewService;
import com.example.recipediscovery.service.RecipeService;
import com.example.recipediscovery.service.TagService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class CommunityController {

    private final RecipeRepository recipeRepo;
    private final KitchenCircleService kitchenCircleService;
    private final RecipeReviewService reviewService;
    private final UserRepository userRepo;
    private final TagService tagService;
    private final RecipeTagRepository recipeTagRepo;
    private final RecipeService recipeService;

    public CommunityController(RecipeRepository recipeRepo,
                               KitchenCircleService kitchenCircleService,
                               RecipeReviewService reviewService,
                               UserRepository userRepo,
                               TagService tagService,
                               RecipeTagRepository recipeTagRepo,
                               RecipeService recipeService) {
        this.recipeRepo    = recipeRepo;
        this.kitchenCircleService = kitchenCircleService;
        this.reviewService = reviewService;
        this.userRepo      = userRepo;
        this.tagService    = tagService;
        this.recipeTagRepo = recipeTagRepo;
        this.recipeService = recipeService;
    }

    @GetMapping("/app/community")
    public String community(@RequestParam(required = false) String q,
                            @RequestParam(required = false) Long tagId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "0") int circlePage,
                            HttpSession session,
                            Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        List<Recipe> feed = kitchenCircleService.getFeed(su.getId(), null);
        List<Recipe> all = recipeService.filterByTitleAndTag(feed, q, tagId);

        // 2) Phân trang an toàn
        int pageSize     = 12;
        int totalRecipes = all.size();
        int totalPages   = (int) Math.ceil(totalRecipes / (double) pageSize);
        if (totalPages < 1) totalPages = 1;
        if (page < 0) page = 0;
        if (page > totalPages - 1) page = totalPages - 1;

        int start = page * pageSize;
        int end   = Math.min(start + pageSize, totalRecipes);

        List<Recipe> currentRecipes = (totalRecipes == 0) ? List.of() : all.subList(start, end);

        model.addAttribute("recipes",       currentRecipes);
        model.addAttribute("keyword",       q);
        model.addAttribute("selectedTagId", tagId);
        model.addAttribute("allTags",       tagService.getActiveTags());
        var ownedCircles = kitchenCircleService.getOwnedCircles(su.getId());
        int circlePageSize = 3;
        int totalCircles = ownedCircles.size();
        int totalCirclePages = Math.max(1, (int) Math.ceil(totalCircles / (double) circlePageSize));
        circlePage = Math.max(0, Math.min(circlePage, totalCirclePages - 1));
        int circleStart = circlePage * circlePageSize;
        int circleEnd = Math.min(circleStart + circlePageSize, totalCircles);
        model.addAttribute("circles", totalCircles == 0 ? List.of() : ownedCircles.subList(circleStart, circleEnd));
        model.addAttribute("ownedCircles",  ownedCircles);
        model.addAttribute("pendingInvites", kitchenCircleService.getPendingInvites(su.getId()));
        model.addAttribute("recipeTagMap", recipeService.getTagMap(currentRecipes));
        model.addAttribute("searchSuggestions", feed.stream().map(Recipe::getTitle).distinct().toList());
        model.addAttribute("searchSuggestionRecipes", feed);
        model.addAttribute("recipeAuthors", userRepo.findAllById(
                currentRecipes.stream().map(Recipe::getUserId).collect(java.util.stream.Collectors.toSet())
        ).stream().collect(java.util.stream.Collectors.toMap(User::getId, u -> u)));
        model.addAttribute("pageNum",       page);
        model.addAttribute("totalPages",    totalPages);
        model.addAttribute("totalRecipes",  totalRecipes);
        model.addAttribute("circlePageNum", circlePage);
        model.addAttribute("totalCirclePages", totalCirclePages);
        model.addAttribute("totalCircles", totalCircles);

        return "user/community-home";
    }

    @GetMapping("/app/community/circles/{circleId}")
    public String circleDetail(@PathVariable Long circleId,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) Long tagId,
                               @RequestParam(defaultValue = "0") int page,
                               HttpSession session,
                               Model model,
                               RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        try {
            var circle = kitchenCircleService.getCircleForMember(su.getId(), circleId);
            List<Recipe> all = kitchenCircleService.getCircleFeed(su.getId(), circleId, q, tagId);

            int pageSize = 12;
            int totalRecipes = all.size();
            int totalPages = Math.max(1, (int) Math.ceil(totalRecipes / (double) pageSize));
            page = Math.max(0, Math.min(page, totalPages - 1));
            int start = page * pageSize;
            int end = Math.min(start + pageSize, totalRecipes);
            List<Recipe> currentRecipes = totalRecipes == 0 ? List.of() : all.subList(start, end);

            model.addAttribute("circle", circle);
            model.addAttribute("recipes", currentRecipes);
            model.addAttribute("keyword", q);
            model.addAttribute("selectedTagId", tagId);
            model.addAttribute("allTags", tagService.getActiveTags());
            model.addAttribute("isOwner", circle.getOwnerId().equals(su.getId()));
            model.addAttribute("members", kitchenCircleService.getMembers(circle.getOwnerId(), circle.getId()));
            model.addAttribute("pendingRequests", circle.getOwnerId().equals(su.getId()) ? kitchenCircleService.getPendingRequests(su.getId(), circle.getId()) : List.of());
            model.addAttribute("recipeTagMap", recipeService.getTagMap(currentRecipes));
            model.addAttribute("recipeAuthors", userRepo.findAllById(
                    currentRecipes.stream().map(Recipe::getUserId).collect(java.util.stream.Collectors.toSet())
            ).stream().collect(java.util.stream.Collectors.toMap(User::getId, u -> u)));
            model.addAttribute("searchSuggestions", kitchenCircleService.getCircleFeed(su.getId(), circleId, null, null).stream().map(Recipe::getTitle).distinct().toList());
            model.addAttribute("searchSuggestionRecipes", kitchenCircleService.getCircleFeed(su.getId(), circleId, null, null));
            model.addAttribute("pageNum", page);
            model.addAttribute("totalPages", totalPages);
            model.addAttribute("totalRecipes", totalRecipes);
            return "user/community-circle";
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/app/community";
        }
    }

    // =========================================================
    // CHI TIẾT CÔNG THỨC TRONG COMMUNITY (có reviews)
    // =========================================================
    @GetMapping("/app/community/{id}")
    public String communityDetail(@PathVariable Long id,
                                  HttpSession session,
                                  Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        Recipe r = recipeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy"));

        if (!kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/community";
        }

        boolean isOwner = r.getUserId().equals(su.getId());

        // --- Lấy thông tin tác giả ---
        User recipeAuthor = userRepo.findById(r.getUserId()).orElse(null);

        // --- Dữ liệu reviews (có kèm replies) ---
        List<RecipeReview>     reviews      = reviewService.getReviewsWithReplies(id);
        Double                 avgRating    = reviewService.getAverageRating(id);
        long                   totalReviews = reviewService.countReviews(id);
        Optional<RecipeReview> userReview   = reviewService.getUserReview(id, su.getId());

        model.addAttribute("recipe",        r);
        model.addAttribute("isOwner",       isOwner);
        model.addAttribute("isCommunity",   true);
        model.addAttribute("recipeAuthor",  recipeAuthor);
        model.addAttribute("reviews",       reviews);
        model.addAttribute("avgRating",     avgRating);
        model.addAttribute("totalReviews",  totalReviews);
        model.addAttribute("userReview",    userReview.orElse(null));
        model.addAttribute("currentUserId", su.getId());
        model.addAttribute("circles",       kitchenCircleService.getMyCircles(su.getId()));
        model.addAttribute("recipeTags", tagService.getTagsByRecipe(id).stream()
                .map(RecipeTag::getTag)
                .filter(java.util.Objects::nonNull)
                .toList());

        return "user/recipe-detail";
    }

    // =========================================================
    // GỬI ĐÁNH GIÁ GỐC
    // =========================================================
    @PostMapping("/app/community/{id}/reviews")
    public String submitReview(@PathVariable Long id,
                               @RequestParam int rating,
                               @RequestParam(required = false) String comment,
                               HttpSession session,
                               RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        if (!kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/community";
        }

        try {
            reviewService.addReview(id, su.getId(), rating, comment);
            redirect.addFlashAttribute("reviewSuccess", "Cảm ơn bạn đã đánh giá!");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("reviewError", e.getMessage());
        }
        return "redirect:/app/community/" + id;
    }

    // =========================================================
    // REPLY MỘT COMMENT
    // =========================================================
    @PostMapping("/app/community/{id}/reviews/{parentId}/reply")
    public String replyReview(@PathVariable Long id,
                              @PathVariable Long parentId,
                              @RequestParam String comment,
                              HttpSession session,
                              RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        if (!kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/community";
        }

        try {
            reviewService.addReply(id, parentId, su.getId(), comment);
            redirect.addFlashAttribute("reviewSuccess", "Đã gửi phản hồi!");
        } catch (Exception e) {
            redirect.addFlashAttribute("reviewError", "Không thể gửi phản hồi: " + e.getMessage());
        }
        return "redirect:/app/community/" + id + "#review-" + parentId;
    }

    // =========================================================
    // CHỈNH SỬA COMMENT / REPLY
    // =========================================================
    @PostMapping("/app/community/{id}/reviews/{reviewId}/edit")
    public String editReview(@PathVariable Long id,
                             @PathVariable Long reviewId,
                             @RequestParam(required = false) String comment,
                             @RequestParam(required = false) Integer rating,
                             HttpSession session,
                             RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        if (!kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/community";
        }

        try {
            reviewService.editReview(reviewId, su.getId(), comment, rating);
            redirect.addFlashAttribute("reviewSuccess", "Đã cập nhật đánh giá!");
        } catch (Exception e) {
            redirect.addFlashAttribute("reviewError", "Không thể sửa: " + e.getMessage());
        }
        return "redirect:/app/community/" + id;
    }

    // =========================================================
    // XÓA REVIEW / REPLY
    // =========================================================
    @PostMapping("/app/community/{id}/reviews/{reviewId}/delete")
    public String deleteReview(@PathVariable Long id,
                               @PathVariable Long reviewId,
                               HttpSession session,
                               RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        if (!kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/community";
        }

        try {
            reviewService.deleteReview(reviewId, su.getId(), false);
            redirect.addFlashAttribute("reviewSuccess", "Đã xóa.");
        } catch (Exception e) {
            redirect.addFlashAttribute("reviewError", "Không thể xóa.");
        }
        return "redirect:/app/community/" + id;
    }
}
