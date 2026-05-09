package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.BulkEmailRecipient;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BulkEmailRecipientRepository extends JpaRepository<BulkEmailRecipient, Long> {

    List<BulkEmailRecipient> findByCampaignIdAndStatus(Long campaignId, String status, Pageable pageable);

    long countByCampaignIdAndStatus(Long campaignId, String status);

    List<BulkEmailRecipient> findByCampaignIdAndStatusAndRetryCountLessThan(
            Long campaignId, String status, int maxRetry, Pageable pageable);
}
