package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {

    List<Tag> findByIsActiveTrueOrderByNameAsc();

    List<Tag> findAllByOrderByNameAsc();

    Optional<Tag> findBySlug(String slug);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);
}
