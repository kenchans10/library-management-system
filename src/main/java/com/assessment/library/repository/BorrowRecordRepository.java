package com.assessment.library.repository;

import com.assessment.library.entity.BorrowRecords;
import com.assessment.library.entity.Members;
import com.assessment.library.enums.BorrowStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BorrowRecordRepository extends JpaRepository<BorrowRecords, Long>, JpaSpecificationExecutor<BorrowRecords> {

    List<BorrowRecords> findByMemberAndStatus(Members member, BorrowStatus status);

    Page<BorrowRecords> findByMemberAndStatus(Members member, BorrowStatus status, Pageable pageable);

    Page<BorrowRecords> findByStatus(BorrowStatus status, Pageable pageable);

    Page<BorrowRecords> findByStatusAndDueDateBefore(BorrowStatus status, LocalDate dueDate, Pageable pageable);

    boolean existsByBookIdAndStatusIn(Long bookId, List<BorrowStatus> statuses);

    boolean existsByMemberIdAndStatusIn(Long memberId, List<BorrowStatus> statuses);
}
