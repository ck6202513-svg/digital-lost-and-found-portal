package com.campus.lostfound.repository;

import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.entity.ClaimStatus;
import com.campus.lostfound.entity.Item;
import com.campus.lostfound.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Optional<Claim> findByClaimCode(String claimCode);

    long countByStatus(ClaimStatus status);

    long countByClaimantAndStatus(User claimant, ClaimStatus status);

    long countByClaimantAndStatusIn(User claimant, List<ClaimStatus> statuses);

    @EntityGraph(attributePaths = {"item", "item.category", "claimant", "lostItem"})
    List<Claim> findByClaimantOrderByCreatedAtDesc(User claimant);

    @EntityGraph(attributePaths = {"item", "claimant"})
    List<Claim> findByItemOrderByCreatedAtDesc(Item item);

    boolean existsByItemAndClaimantAndStatusIn(Item item, User claimant, List<ClaimStatus> statuses);

    long countByItemAndStatusIn(Item item, List<ClaimStatus> statuses);

    @EntityGraph(attributePaths = {"item", "item.category", "claimant", "lostItem"})
    @Query("""
            SELECT c FROM Claim c
            JOIN c.item i
            JOIN i.category cat
            JOIN c.claimant cl
            LEFT JOIN c.lostItem li
            WHERE (:status IS NULL OR c.status = :status)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(c.claimCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.reportCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(cl.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(cl.studentId) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.createdAt DESC
            """)
    Page<Claim> searchClaims(@Param("status") ClaimStatus status, @Param("keyword") String keyword, Pageable pageable);
}
