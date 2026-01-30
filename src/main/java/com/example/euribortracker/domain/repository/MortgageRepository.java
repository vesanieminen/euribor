package com.example.euribortracker.domain.repository;

import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.EuriborTenor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MortgageRepository extends JpaRepository<Mortgage, Long> {

    List<Mortgage> findAllByOrderByCreatedAtDesc();

    List<Mortgage> findByTenorOrderByCreatedAtDesc(EuriborTenor tenor);

    List<Mortgage> findByNameContainingIgnoreCaseOrderByCreatedAtDesc(String name);

    @Query("SELECT m FROM Mortgage m ORDER BY m.updatedAt DESC LIMIT :limit")
    List<Mortgage> findRecentlyUpdated(int limit);

    boolean existsByName(String name);
}
