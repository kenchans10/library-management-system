package com.assessment.library.repository;

import com.assessment.library.entity.Members;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Members, Long>, JpaSpecificationExecutor<Members> {
    // Check if email already exists
    Optional<Members> findByEmail(String email);

    boolean existsByIdAndActiveTrue(Long memberId);

//    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Members b WHERE b.id = :memberId AND b.returned = false")
//    boolean existsByIdAndReturnedFalse(Long memberId);

}
