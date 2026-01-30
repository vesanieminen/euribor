package com.example.euribortracker.domain.repository;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface EuriborRateRepository extends JpaRepository<EuriborRate, Long> {

    Optional<EuriborRate> findTopByTenorOrderByDateDesc(EuriborTenor tenor);

    List<EuriborRate> findByTenorOrderByDateDesc(EuriborTenor tenor);

    List<EuriborRate> findByTenorAndDateBetweenOrderByDateAsc(
            EuriborTenor tenor,
            LocalDate startDate,
            LocalDate endDate
    );

    List<EuriborRate> findByDateBetweenOrderByDateAscTenorAsc(
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("SELECT e FROM EuriborRate e WHERE e.tenor = :tenor ORDER BY e.date DESC LIMIT :limit")
    List<EuriborRate> findRecentByTenor(
            @Param("tenor") EuriborTenor tenor,
            @Param("limit") int limit
    );

    @Query("SELECT e FROM EuriborRate e WHERE e.date = " +
            "(SELECT MAX(e2.date) FROM EuriborRate e2)")
    List<EuriborRate> findAllLatest();

    @Query("SELECT e FROM EuriborRate e WHERE e.date = " +
            "(SELECT MAX(e2.date) FROM EuriborRate e2 WHERE e2.tenor = :tenor) AND e.tenor = :tenor")
    Optional<EuriborRate> findLatestByTenor(@Param("tenor") EuriborTenor tenor);

    boolean existsByTenorAndDate(EuriborTenor tenor, LocalDate date);

    @Query("SELECT DISTINCT e.date FROM EuriborRate e ORDER BY e.date DESC LIMIT 30")
    List<LocalDate> findDistinctDatesLast30Days();

    @Query("SELECT COUNT(DISTINCT e.date) FROM EuriborRate e WHERE e.date >= :startDate")
    long countDistinctDatesSince(@Param("startDate") LocalDate startDate);
}
