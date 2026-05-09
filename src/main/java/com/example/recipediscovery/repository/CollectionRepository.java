package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CollectionRepository extends JpaRepository<Collection, Long> {

    List<Collection> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Collection> findByIdAndUserId(Long id, Long userId);

    Optional<Collection> findByShareToken(String shareToken);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);

    List<Collection> findByVisibilityOrderByCreatedAtDesc(String visibility);
}
