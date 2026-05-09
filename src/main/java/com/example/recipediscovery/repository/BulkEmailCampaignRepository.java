package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.BulkEmailCampaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BulkEmailCampaignRepository extends JpaRepository<BulkEmailCampaign, Long> {

    List<BulkEmailCampaign> findAllByOrderByCreatedAtDesc();

    List<BulkEmailCampaign> findByStatus(String status);
}
