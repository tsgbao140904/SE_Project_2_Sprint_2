package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.KitchenCircle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface KitchenCircleRepository extends JpaRepository<KitchenCircle, Long> {
    List<KitchenCircle> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    Optional<KitchenCircle> findByInviteToken(String inviteToken);

    @Query("select distinct c from KitchenCircle c " +
            "where c.ownerId = :userId " +
            "or c.id in (select m.circleId from KitchenCircleMember m " +
            "            where m.userId = :userId and m.status = 'ACTIVE') " +
            "order by c.createdAt desc")
    List<KitchenCircle> findActiveCirclesForUser(@Param("userId") Long userId);
}
