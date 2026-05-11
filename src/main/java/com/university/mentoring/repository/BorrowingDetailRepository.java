package com.university.mentoring.repository;

import com.university.mentoring.entity.BorrowingDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BorrowingDetailRepository extends JpaRepository<BorrowingDetail, Long> {

    @Query("SELECT e.name, SUM(bd.quantity) FROM BorrowingDetail bd " +
           "JOIN bd.equipment e " +
           "GROUP BY e.equipmentId " +
           "ORDER BY SUM(bd.quantity) DESC")
    List<Object[]> getMostBorrowedEquipment();
}
