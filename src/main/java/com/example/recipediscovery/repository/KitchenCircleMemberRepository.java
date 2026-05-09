package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.KitchenCircleMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KitchenCircleMemberRepository extends JpaRepository<KitchenCircleMember, Long> {
    boolean existsByCircleIdAndUserId(Long circleId, Long userId);
    boolean existsByCircleIdAndUserIdAndStatus(Long circleId, Long userId, String status);
    Optional<KitchenCircleMember> findByCircleIdAndUserId(Long circleId, Long userId);
    List<KitchenCircleMember> findByCircleIdOrderByCreatedAtAsc(Long circleId);
    List<KitchenCircleMember> findByCircleIdAndStatusOrderByCreatedAtAsc(Long circleId, String status);
    List<KitchenCircleMember> findByUserId(Long userId);
    List<KitchenCircleMember> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, String status);
    void deleteByCircleIdAndUserId(Long circleId, Long userId);
}
