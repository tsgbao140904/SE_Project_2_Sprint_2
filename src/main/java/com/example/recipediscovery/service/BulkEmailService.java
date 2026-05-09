package com.example.recipediscovery.service;

import com.example.recipediscovery.model.*;
import com.example.recipediscovery.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;

@Service
public class BulkEmailService {

    private static final Logger logger = LoggerFactory.getLogger(BulkEmailService.class);

    private final BulkEmailCampaignRepository campaignRepo;
    private final BulkEmailRecipientRepository recipientRepo;
    private final EmailTemplateRepository templateRepo;
    private final UserRepository userRepo;
    private final EmailService emailService;

    public BulkEmailService(BulkEmailCampaignRepository campaignRepo,
                            BulkEmailRecipientRepository recipientRepo,
                            EmailTemplateRepository templateRepo,
                            UserRepository userRepo,
                            EmailService emailService) {
        this.campaignRepo = campaignRepo;
        this.recipientRepo = recipientRepo;
        this.templateRepo = templateRepo;
        this.userRepo = userRepo;
        this.emailService = emailService;
    }

    // ========== TEMPLATE ==========
    public List<EmailTemplate> getAllTemplates() { return templateRepo.findAllByOrderByCreatedAtDesc(); }

    public EmailTemplate getTemplateById(Long id) {
        return templateRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Template không tồn tại!"));
    }

    public EmailTemplate createTemplate(String name, String subject, String body, Long adminId) {
        if (templateRepo.existsByNameIgnoreCase(name.trim()))
            throw new IllegalStateException("Template '" + name + "' đã tồn tại!");
        EmailTemplate t = new EmailTemplate();
        t.setName(name.trim()); t.setSubject(subject); t.setBody(body); t.setCreatedBy(adminId);
        return templateRepo.save(t);
    }

    public EmailTemplate updateTemplate(Long id, String name, String subject, String body) {
        EmailTemplate t = getTemplateById(id);
        if (templateRepo.existsByNameIgnoreCaseAndIdNot(name.trim(), id))
            throw new IllegalStateException("Template '" + name + "' đã tồn tại!");
        t.setName(name.trim()); t.setSubject(subject); t.setBody(body);
        return templateRepo.save(t);
    }

    public void deleteTemplate(Long id) { templateRepo.deleteById(id); }

    // ========== CAMPAIGN ==========
    public List<BulkEmailCampaign> getAllCampaigns() { return campaignRepo.findAllByOrderByCreatedAtDesc(); }

    public BulkEmailCampaign getCampaignById(Long id) {
        return campaignRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Campaign không tồn tại!"));
    }

    @Transactional
    public BulkEmailCampaign createCampaign(String subject, String body, String filterCriteria,
                                            Long templateId, Long adminId, List<User> recipients) {
        BulkEmailCampaign c = new BulkEmailCampaign();
        c.setSubject(subject); c.setBody(body); c.setFilterCriteria(filterCriteria);
        c.setTemplateId(templateId); c.setCreatedBy(adminId);
        c.setTotalRecipients(recipients.size());
        c.setStatus("DRAFT");
        c = campaignRepo.save(c);

        for (User u : recipients) {
            BulkEmailRecipient r = new BulkEmailRecipient();
            r.setCampaignId(c.getId()); r.setUserId(u.getId()); r.setEmail(u.getEmail());
            recipientRepo.save(r);
        }
        return c;
    }

    @Transactional
    public void startCampaign(Long campaignId) {
        BulkEmailCampaign c = getCampaignById(campaignId);
        if (!c.isDraft()) throw new IllegalStateException("Chỉ campaign DRAFT mới được gửi!");
        c.setStatus("SENDING"); c.setStartedAt(new Timestamp(System.currentTimeMillis()));
        campaignRepo.save(c);
    }

    @Transactional
    public void cancelCampaign(Long campaignId) {
        BulkEmailCampaign c = getCampaignById(campaignId);
        if (c.isCompleted()) throw new IllegalStateException("Campaign đã hoàn thành!");
        c.setStatus("CANCELLED");
        campaignRepo.save(c);
    }

    // ========== FILTER USERS ==========
    public List<User> filterUsers(String role, String status, Integer inactiveDays) {
        List<User> all = userRepo.findAll();
        return all.stream()
                .filter(u -> u.getEmail() != null && !u.getEmail().isBlank())
                .filter(u -> role == null || role.isBlank() || role.equalsIgnoreCase(u.getRole()))
                .filter(u -> status == null || status.isBlank() || status.equalsIgnoreCase(u.getStatus()))
                .filter(u -> {
                    if (inactiveDays == null || inactiveDays <= 0) return true;
                    long days = (System.currentTimeMillis() - u.getUpdatedAt().getTime()) / (1000*60*60*24);
                    return days >= inactiveDays;
                })
                .toList();
    }

    // ========== BATCH SEND (called by scheduler) ==========
    @Transactional
    public int processBatch(Long campaignId, int batchSize) {
        BulkEmailCampaign campaign = getCampaignById(campaignId);
        if (campaign.isCancelled()) return 0;

        List<BulkEmailRecipient> pending = recipientRepo.findByCampaignIdAndStatus(
                campaignId, "PENDING", PageRequest.of(0, batchSize));

        if (pending.isEmpty()) {
            campaign.setStatus("COMPLETED");
            campaign.setCompletedAt(new Timestamp(System.currentTimeMillis()));
            campaignRepo.save(campaign);
            return 0;
        }

        int sent = 0;
        for (BulkEmailRecipient r : pending) {
            try {
                emailService.sendGenericEmail(r.getEmail(), campaign.getSubject(), campaign.getBody());
                r.setStatus("SENT"); r.setSentAt(new Timestamp(System.currentTimeMillis()));
                campaign.setSentCount(campaign.getSentCount() + 1);
                sent++;
            } catch (Exception e) {
                r.setStatus("FAILED"); r.setErrorMessage(e.getMessage());
                r.setRetryCount(r.getRetryCount() + 1);
                campaign.setFailedCount(campaign.getFailedCount() + 1);
                logger.error("Failed to send email to {}: {}", r.getEmail(), e.getMessage());
            }
            recipientRepo.save(r);
        }
        campaignRepo.save(campaign);
        return sent;
    }

    @Transactional
    public int retryFailed(Long campaignId, int batchSize) {
        BulkEmailCampaign campaign = getCampaignById(campaignId);
        if (!campaign.isSending()) return 0;

        List<BulkEmailRecipient> failed = recipientRepo
                .findByCampaignIdAndStatusAndRetryCountLessThan(campaignId, "FAILED", 3, PageRequest.of(0, batchSize));

        int retried = 0;
        for (BulkEmailRecipient r : failed) {
            try {
                emailService.sendGenericEmail(r.getEmail(), campaign.getSubject(), campaign.getBody());
                r.setStatus("SENT"); r.setSentAt(new Timestamp(System.currentTimeMillis()));
                campaign.setSentCount(campaign.getSentCount() + 1);
                campaign.setFailedCount(Math.max(0, campaign.getFailedCount() - 1));
                retried++;
            } catch (Exception e) {
                r.setRetryCount(r.getRetryCount() + 1);
                r.setErrorMessage(e.getMessage());
            }
            recipientRepo.save(r);
        }
        campaignRepo.save(campaign);
        return retried;
    }
}
