package com.example.recipediscovery.scheduler;

import com.example.recipediscovery.model.BulkEmailCampaign;
import com.example.recipediscovery.repository.BulkEmailCampaignRepository;
import com.example.recipediscovery.service.BulkEmailService;
import com.example.recipediscovery.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BulkEmailScheduler {

    private static final Logger logger = LoggerFactory.getLogger(BulkEmailScheduler.class);
    private static final int BATCH_SIZE = 50;

    private final BulkEmailCampaignRepository campaignRepo;
    private final BulkEmailService bulkEmailService;
    private final NotificationService notificationService;

    public BulkEmailScheduler(BulkEmailCampaignRepository campaignRepo,
                              BulkEmailService bulkEmailService,
                              NotificationService notificationService) {
        this.campaignRepo = campaignRepo;
        this.bulkEmailService = bulkEmailService;
        this.notificationService = notificationService;
    }

    /**
     * Xử lý gửi bulk email mỗi 30 giây
     */
    @Scheduled(fixedDelay = 30000)
    public void processBulkEmails() {
        List<BulkEmailCampaign> sending = campaignRepo.findByStatus("SENDING");
        if (sending.isEmpty()) return;

        for (BulkEmailCampaign campaign : sending) {
            try {
                logger.info("📧 Processing campaign #{} - {}", campaign.getId(), campaign.getSubject());
                int sent = bulkEmailService.processBatch(campaign.getId(), BATCH_SIZE);
                logger.info("📧 Sent {} emails for campaign #{}", sent, campaign.getId());

                // Retry failed
                int retried = bulkEmailService.retryFailed(campaign.getId(), BATCH_SIZE);
                if (retried > 0) {
                    logger.info("🔄 Retried {} failed emails for campaign #{}", retried, campaign.getId());
                }

                // Rate limit: sleep 1 giây giữa các campaign
                Thread.sleep(1000);
            } catch (Exception e) {
                logger.error("Error processing campaign #{}: {}", campaign.getId(), e.getMessage());
            }
        }
    }

    /**
     * Cleanup notifications cũ hơn 90 ngày — chạy lúc 03:00 mỗi ngày
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupOldNotifications() {
        int deleted = notificationService.cleanupOld();
        if (deleted > 0) {
            logger.info("🗑️ Cleaned up {} old notifications", deleted);
        }
    }
}
