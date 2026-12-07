package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ApprovalStatus;
import com.campus.lostfound.entity.Item;
import com.campus.lostfound.entity.ItemStatus;
import com.campus.lostfound.entity.ItemType;
import com.campus.lostfound.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    @Override
    @EntityGraph(attributePaths = {"category", "reporter"})
    Optional<Item> findById(Long id);

    Optional<Item> findByReportCode(String reportCode);

    long countByItemType(ItemType itemType);

    long countByItemTypeAndApprovalStatus(ItemType itemType, ApprovalStatus approvalStatus);

    long countByStatus(ItemStatus status);

    long countByApprovalStatus(ApprovalStatus approvalStatus);

    long countByReporterAndItemType(User reporter, ItemType itemType);

    long countByReporterAndStatus(User reporter, ItemStatus status);

    @EntityGraph(attributePaths = {"category"})
    List<Item> findTop6ByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus approvalStatus);

    @EntityGraph(attributePaths = {"category", "reporter"})
    List<Item> findByReporterOrderByCreatedAtDesc(User reporter);

    @EntityGraph(attributePaths = {"category", "reporter"})
    List<Item> findByReporterAndItemTypeOrderByCreatedAtDesc(User reporter, ItemType itemType);

    @EntityGraph(attributePaths = {"category", "reporter"})
    List<Item> findByItemTypeAndApprovalStatusAndStatusNotOrderByCreatedAtDesc(
            ItemType itemType, ApprovalStatus approvalStatus, ItemStatus excludedStatus);

    @EntityGraph(attributePaths = {"category"})
    @Query("""
            SELECT i FROM Item i
            JOIN i.category c
            WHERE i.itemType = :itemType
              AND i.approvalStatus = com.campus.lostfound.entity.ApprovalStatus.APPROVED
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.reportCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:categoryId IS NULL OR c.id = :categoryId)
              AND (:location IS NULL OR :location = ''
                   OR LOWER(i.location) LIKE LOWER(CONCAT('%', :location, '%')))
              AND (:dateFrom IS NULL OR i.itemDate >= :dateFrom)
              AND (:dateTo IS NULL OR i.itemDate <= :dateTo)
              AND (:status IS NULL OR i.status = :status)
            """)
    Page<Item> searchPublicItems(
            @Param("itemType") ItemType itemType,
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("location") String location,
            @Param("dateFrom") LocalDate dateFrom,
            @Param("dateTo") LocalDate dateTo,
            @Param("status") ItemStatus status,
            Pageable pageable);

    @EntityGraph(attributePaths = {"category", "reporter"})
    @Query("""
            SELECT i FROM Item i
            JOIN i.category c
            JOIN i.reporter r
            WHERE (:itemType IS NULL OR i.itemType = :itemType)
              AND (:approvalStatus IS NULL OR i.approvalStatus = :approvalStatus)
              AND (:status IS NULL OR i.status = :status)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.reportCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(r.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(i.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Item> searchAdminItems(
            @Param("itemType") ItemType itemType,
            @Param("approvalStatus") ApprovalStatus approvalStatus,
            @Param("status") ItemStatus status,
            @Param("keyword") String keyword,
            Pageable pageable);

    @Query("SELECT c.name, COUNT(i) FROM Item i JOIN i.category c GROUP BY c.name ORDER BY COUNT(i) DESC")
    List<Object[]> countItemsByCategory();

    @Query("SELECT DISTINCT i.location FROM Item i WHERE i.approvalStatus = com.campus.lostfound.entity.ApprovalStatus.APPROVED ORDER BY i.location ASC")
    List<String> findDistinctApprovedLocations();

    boolean existsByReporterAndItemTypeAndTitleIgnoreCaseAndItemDate(
            User reporter, ItemType itemType, String title, LocalDate itemDate);
}
