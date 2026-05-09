package com.example.recipediscovery.service;

import com.example.recipediscovery.model.KitchenCircle;
import com.example.recipediscovery.model.KitchenCircleMember;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.model.RecipeShare;
import com.example.recipediscovery.model.User;
import com.example.recipediscovery.repository.KitchenCircleMemberRepository;
import com.example.recipediscovery.repository.KitchenCircleRepository;
import com.example.recipediscovery.repository.RecipeRepository;
import com.example.recipediscovery.repository.RecipeShareRepository;
import com.example.recipediscovery.repository.RecipeTagRepository;
import com.example.recipediscovery.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class KitchenCircleService {

    private final KitchenCircleRepository circleRepo;
    private final KitchenCircleMemberRepository memberRepo;
    private final RecipeShareRepository shareRepo;
    private final RecipeRepository recipeRepo;
    private final RecipeTagRepository recipeTagRepo;
    private final UserRepository userRepo;
    private final NotificationService notificationService;

    public KitchenCircleService(KitchenCircleRepository circleRepo,
                                KitchenCircleMemberRepository memberRepo,
                                RecipeShareRepository shareRepo,
                                RecipeRepository recipeRepo,
                                RecipeTagRepository recipeTagRepo,
                                UserRepository userRepo,
                                NotificationService notificationService) {
        this.circleRepo = circleRepo;
        this.memberRepo = memberRepo;
        this.shareRepo = shareRepo;
        this.recipeRepo = recipeRepo;
        this.recipeTagRepo = recipeTagRepo;
        this.userRepo = userRepo;
        this.notificationService = notificationService;
    }

    public List<Recipe> getFeed(Long userId, String keyword) {
        return filterRecipes(recipeRepo.findKitchenCircleFeed(userId), keyword, null);
    }

    public List<Recipe> getCircleFeed(Long userId, Long circleId, String keyword, Long tagId) {
        KitchenCircle circle = getCircleForMember(userId, circleId);
        return filterRecipes(recipeRepo.findCircleFeed(circle.getId()), keyword, tagId);
    }

    public KitchenCircle getCircleForMember(Long userId, Long circleId) {
        KitchenCircle circle = circleRepo.findById(circleId)
                .orElseThrow(() -> new IllegalArgumentException("Vòng Bếp không tồn tại."));
        if (circle.getOwnerId().equals(userId)
                || memberRepo.existsByCircleIdAndUserIdAndStatus(circleId, userId, "ACTIVE")) {
            return circle;
        }
        throw new IllegalArgumentException("Bạn chưa tham gia Vòng Bếp này.");
    }

    public boolean canViewRecipe(Long recipeId, Long userId) {
        Recipe recipe = recipeRepo.findById(recipeId).orElse(null);
        if (recipe == null || userId == null) {
            return false;
        }
        if (recipe.getUserId().equals(userId)) {
            return true;
        }

        List<Long> circleIds = memberRepo.findByUserId(userId).stream()
                .filter(m -> "ACTIVE".equals(m.getStatus()))
                .map(KitchenCircleMember::getCircleId)
                .toList();
        if (circleIds.isEmpty()) {
            return shareRepo.existsByRecipeIdAndTargetUserId(recipeId, userId);
        }
        return shareRepo.existsByRecipeIdAndTargetUserIdOrRecipeIdAndCircleIdIn(
                recipeId, userId, recipeId, circleIds);
    }

    public List<KitchenCircle> getOwnedCircles(Long ownerId) {
        return circleRepo.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    public List<KitchenCircle> getMyCircles(Long userId) {
        return circleRepo.findActiveCirclesForUser(userId);
    }

    public List<KitchenCircleMember> getPendingInvites(Long userId) {
        return memberRepo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, "PENDING").stream()
                .filter(m -> "EMAIL".equals(m.getInvitationType()))
                .toList();
    }

    public List<KitchenCircleMember> getMembers(Long ownerId, Long circleId) {
        KitchenCircle circle = getCircleForOwner(ownerId, circleId);
        return memberRepo.findByCircleIdOrderByCreatedAtAsc(circle.getId());
    }

    public List<KitchenCircleMember> getPendingRequests(Long ownerId, Long circleId) {
        KitchenCircle circle = getCircleForOwner(ownerId, circleId);
        return memberRepo.findByCircleIdAndStatusOrderByCreatedAtAsc(circle.getId(), "PENDING");
    }

    @Transactional
    public KitchenCircle createCircle(Long ownerId, String name, String description) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên circle không được để trống.");
        }

        KitchenCircle circle = new KitchenCircle();
        circle.setOwnerId(ownerId);
        circle.setName(name.trim());
        circle.setDescription(trimToNull(description));
        circle.setInviteToken(UUID.randomUUID().toString().replace("-", ""));
        circle.setAccentColor("#0f766e");
        KitchenCircle saved = circleRepo.save(circle);

        KitchenCircleMember ownerMember = new KitchenCircleMember();
        ownerMember.setCircleId(saved.getId());
        ownerMember.setUserId(ownerId);
        ownerMember.setRole("OWNER");
        ownerMember.setStatus("ACTIVE");
        ownerMember.setInvitationType("OWNER");
        memberRepo.save(ownerMember);

        return saved;
    }

    @Transactional
    public void addMemberByEmail(Long ownerId, Long circleId, String email) {
        KitchenCircle circle = getCircleForOwner(ownerId, circleId);
        User user = userRepo.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng với email này."));

        if (user.getId().equals(ownerId)) {
            throw new IllegalArgumentException("Chủ Vòng Bếp đã là thành viên.");
        }

        if (memberRepo.existsByCircleIdAndUserIdAndStatus(circle.getId(), user.getId(), "ACTIVE")) {
            return;
        }

        KitchenCircleMember member = memberRepo.findByCircleIdAndUserId(circle.getId(), user.getId())
                .orElseGet(KitchenCircleMember::new);
        member.setCircleId(circle.getId());
        member.setUserId(user.getId());
        member.setRole("MEMBER");
        member.setStatus("PENDING");
        member.setInvitationType("EMAIL");
        member.setInvitedBy(ownerId);
        member.setRespondedAt(null);
        memberRepo.save(member);
        notificationService.create(user.getId(), "CIRCLE_INVITE",
                "Bạn được mời vào Vòng Bếp",
                "Chủ Vòng Bếp đã mời bạn tham gia: " + circle.getName(),
                "CIRCLE", circle.getId());
    }

    @Transactional
    public void requestJoinByToken(Long userId, String token) {
        KitchenCircle circle = circleRepo.findByInviteToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Link mời không hợp lệ."));
        if (circle.getOwnerId().equals(userId)
                || memberRepo.existsByCircleIdAndUserIdAndStatus(circle.getId(), userId, "ACTIVE")) {
            return;
        }

        KitchenCircleMember member = memberRepo.findByCircleIdAndUserId(circle.getId(), userId)
                .orElseGet(KitchenCircleMember::new);
        member.setCircleId(circle.getId());
        member.setUserId(userId);
        member.setRole("MEMBER");
        member.setStatus("PENDING");
        member.setInvitationType("LINK");
        member.setInvitedBy(circle.getOwnerId());
        member.setRespondedAt(null);
        memberRepo.save(member);

        notificationService.create(circle.getOwnerId(), "CIRCLE_JOIN_REQUEST",
                "Có yêu cầu tham gia Vòng Bếp",
                "Một người dùng vừa xin tham gia: " + circle.getName(),
                "CIRCLE", circle.getId());
    }

    @Transactional
    public void respondToEmailInvite(Long userId, Long circleId, boolean accept) {
        KitchenCircleMember member = memberRepo.findByCircleIdAndUserId(circleId, userId)
                .filter(m -> "PENDING".equals(m.getStatus()) && "EMAIL".equals(m.getInvitationType()))
                .orElseThrow(() -> new IllegalArgumentException("Lời mời không tồn tại."));
        if (accept) {
            member.setStatus("ACTIVE");
            member.setRespondedAt(new Timestamp(System.currentTimeMillis()));
            memberRepo.save(member);
        } else {
            memberRepo.delete(member);
        }
    }

    @Transactional
    public void reviewJoinRequest(Long ownerId, Long circleId, Long memberId, boolean approve) {
        KitchenCircle circle = getCircleForOwner(ownerId, circleId);
        KitchenCircleMember member = memberRepo.findById(memberId)
                .filter(m -> m.getCircleId().equals(circle.getId()))
                .filter(m -> "PENDING".equals(m.getStatus()))
                .filter(m -> "LINK".equals(m.getInvitationType()))
                .orElseThrow(() -> new IllegalArgumentException("Yêu cầu tham gia không tồn tại."));
        if (approve) {
            member.setStatus("ACTIVE");
            member.setRespondedAt(new Timestamp(System.currentTimeMillis()));
            memberRepo.save(member);
            notificationService.create(member.getUserId(), "CIRCLE_JOIN_APPROVED",
                    "Yêu cầu tham gia đã được duyệt",
                    "Bạn đã được thêm vào Vòng Bếp: " + circle.getName(),
                    "CIRCLE", circle.getId());
        } else {
            memberRepo.delete(member);
            notificationService.create(member.getUserId(), "CIRCLE_JOIN_REJECTED",
                    "Yêu cầu tham gia bị từ chối",
                    "Chủ Vòng Bếp đã từ chối yêu cầu tham gia: " + circle.getName(),
                    "CIRCLE", circle.getId());
        }
    }

    @Transactional
    public void shareRecipe(Long ownerId,
                            Long recipeId,
                            String targetEmail,
                            Long circleId,
                            String message) {
        Recipe recipe = recipeRepo.findById(recipeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy công thức."));
        if (!recipe.getUserId().equals(ownerId)) {
            throw new IllegalArgumentException("Bạn chỉ có thể chia sẻ công thức của chính mình.");
        }

        boolean hasEmail = targetEmail != null && !targetEmail.trim().isEmpty();
        boolean hasCircle = circleId != null;
        if (!hasEmail && !hasCircle) {
            throw new IllegalArgumentException("Hãy nhập email người nhận hoặc chọn circle.");
        }

        if (hasEmail) {
            User targetUser = userRepo.findByEmail(normalizeEmail(targetEmail))
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người nhận với email này."));
            if (!targetUser.getId().equals(ownerId)
                    && !shareRepo.existsByRecipeIdAndTargetUserId(recipeId, targetUser.getId())) {
                RecipeShare share = baseShare(ownerId, recipeId, message);
                share.setShareType("USER");
                share.setTargetUserId(targetUser.getId());
                shareRepo.save(share);
                notifySharedRecipe(targetUser.getId(), recipe);
            }
        }

        if (hasCircle) {
            KitchenCircle circle = getCircleForOwner(ownerId, circleId);
            if (!shareRepo.existsByRecipeIdAndCircleId(recipeId, circle.getId())) {
                RecipeShare share = baseShare(ownerId, recipeId, message);
                share.setShareType("CIRCLE");
                share.setCircleId(circle.getId());
                shareRepo.save(share);
                memberRepo.findByCircleIdAndStatusOrderByCreatedAtAsc(circle.getId(), "ACTIVE").stream()
                        .map(KitchenCircleMember::getUserId)
                        .filter(memberId -> !memberId.equals(ownerId))
                        .forEach(memberId -> notifySharedRecipe(memberId, recipe));
            }
        }

        recipe.setIsPublic(0);
        recipe.setShareStatus("SHARED");
        recipe.setShareRejectedReason(null);
        recipeRepo.save(recipe);
    }

    public List<RecipeShare> getSharesForRecipe(Long ownerId, Long recipeId) {
        Recipe recipe = recipeRepo.findById(recipeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy công thức."));
        if (!recipe.getUserId().equals(ownerId)) {
            return List.of();
        }
        return shareRepo.findByRecipeIdOrderByCreatedAtDesc(recipeId);
    }

    private RecipeShare baseShare(Long ownerId, Long recipeId, String message) {
        RecipeShare share = new RecipeShare();
        share.setOwnerId(ownerId);
        share.setRecipeId(recipeId);
        share.setMessage(trimToNull(message));
        return share;
    }

    private KitchenCircle getCircleForOwner(Long ownerId, Long circleId) {
        return circleRepo.findById(circleId)
                .filter(c -> c.getOwnerId().equals(ownerId))
                .orElseThrow(() -> new IllegalArgumentException("Circle không tồn tại hoặc không thuộc về bạn."));
    }

    private void notifySharedRecipe(Long userId, Recipe recipe) {
        notificationService.create(userId, "RECIPE_SHARED",
                "Có công thức mới trong Vòng Bếp",
                "Một công thức vừa được chia sẻ với bạn: " + recipe.getTitle(),
                "RECIPE", recipe.getId());
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private List<Recipe> filterRecipes(List<Recipe> recipes, String keyword, Long tagId) {
        List<Recipe> filtered = recipes == null ? List.of() : recipes;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase(Locale.ROOT);
            filtered = filtered.stream()
                    .filter(r -> contains(r.getTitle(), kw))
                    .toList();
        }
        if (tagId != null) {
            java.util.Set<Long> recipeIds = recipeTagRepo.findByTagId(tagId).stream()
                    .map(com.example.recipediscovery.model.RecipeTag::getRecipeId)
                    .collect(java.util.stream.Collectors.toSet());
            filtered = filtered.stream()
                    .filter(r -> recipeIds.contains(r.getId()))
                    .toList();
        }
        return filtered;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
