package com.example.recipediscovery.service;

import com.example.recipediscovery.model.Notification;
import com.example.recipediscovery.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifRepo;

    public NotificationService(NotificationRepository notifRepo) {
        this.notifRepo = notifRepo;
    }

    /**
     * Tạo notification với dedupe key (tránh gửi trùng)
     */
    public Notification create(Long userId, String type, String title, String message,
                               String referenceType, Long referenceId) {
        // Tạo dedupe key
        String dedupeKey = type + ":" + referenceType + ":" + referenceId + ":user:" + userId;

        if (notifRepo.existsByDedupeKey(dedupeKey)) {
            logger.debug("Notification already exists with dedupeKey: {}", dedupeKey);
            return null;
        }

        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType(type);
            n.setTitle(title);
            n.setMessage(message);
            n.setReferenceType(referenceType);
            n.setReferenceId(referenceId);
            n.setDedupeKey(dedupeKey);
            return notifRepo.save(n);
        } catch (DataIntegrityViolationException e) {
            // Race condition — dedupe key đã tồn tại
            logger.debug("Duplicate notification caught by constraint: {}", dedupeKey);
            return null;
        }
    }

    /**
     * Tạo notification không dedupe (cho meal reminder mỗi ngày)
     */
    public Notification createSimple(Long userId, String type, String title, String message,
                                     String referenceType, Long referenceId) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);
        // Không set dedupeKey → cho phép duplicate
        return notifRepo.save(n);
    }

    /**
     * Danh sách notification của user (phân trang)
     */
    public Page<Notification> getByUser(Long userId, int page, int size) {
        return notifRepo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
    }

    /**
     * Đếm unread
     */
    public long countUnread(Long userId) {
        return notifRepo.countByUserIdAndIsRead(userId, false);
    }

    /**
     * Đánh dấu đã đọc 1 notification
     */
    public void markAsRead(Long notifId, Long userId) {
        Notification n = notifRepo.findByIdAndUserId(notifId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông báo!"));
        n.setIsRead(true);
        notifRepo.save(n);
    }

    /**
     * Đánh dấu tất cả đã đọc
     */
    @Transactional
    public int markAllAsRead(Long userId) {
        return notifRepo.markAllAsRead(userId);
    }

    /**
     * Cleanup: xóa notification cũ hơn 90 ngày
     */
    @Transactional
    public int cleanupOld() {
        long ninetyDaysAgo = System.currentTimeMillis() - (90L * 24 * 60 * 60 * 1000);
        return notifRepo.deleteOlderThan(new Timestamp(ninetyDaysAgo));
    }
}
