package com.assessment.library.service;

import com.assessment.library.dto.MemberRequest;
import com.assessment.library.dto.MemberResponse;
import com.assessment.library.dto.MemberUpdateRequest;
import com.assessment.library.entity.Members;
import com.assessment.library.enums.BorrowStatus;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.mapper.MemberMapper;
import com.assessment.library.repository.BorrowRecordRepository;
import com.assessment.library.repository.MemberRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final MemberMapper memberMapper;

    private static final String MEMBER_NOT_FOUND = "Member record not found";

    private static final List<BorrowStatus> ACTIVE_LOAN_STATUSES =
            List.of(BorrowStatus.BORROWED);

    // Create member
    @Transactional
    public MemberResponse createMember(MemberRequest request) {
        // You may want to check unique email or memberId here
        Members b = new Members();
        b.setName(request.name());
        b.setEmail(request.email());
        b.setActive(request.active());
        Members saved = memberRepository.save(b);
        return memberMapper.toResponse(saved);
    }

    // Update member
    @Transactional
    public MemberResponse updateMember(Long id, MemberUpdateRequest request) {
        Members b = getMemberOrThrow(id);

        b.setName(request.name());
        b.setEmail(request.email());
        Members saved = memberRepository.save(b);
        return memberMapper.toResponse(saved);
    }

    // Delete
    @Transactional
    public void deleteMember(Long id) {
        Members member = getMemberOrThrow(id);

        if (borrowRecordRepository.existsByMemberIdAndStatusIn(id, ACTIVE_LOAN_STATUSES)) {
            throw new ConflictException("Member has unreturned books");
        }

        memberRepository.delete(member);
    }

    // Get by email/id
    @Transactional
    public Page<MemberResponse> searchMembers(String email, String id, Pageable pageable) {
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasId = id != null && !id.isBlank();

        if (!hasEmail && !hasId) {
            return Page.empty(pageable);
        }

        Specification<Members> spec = (root, q, cb) -> {
            if (hasEmail) {
                return cb.equal(root.get("email"), email.trim());
            }
            List<Predicate> predicates = new ArrayList<>();
            if (hasId) {
                predicates.add(cb.equal(root.get("id"), Long.parseLong(id)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return memberRepository.findAll(spec, pageable).map(memberMapper::toResponse);
    }

    // List all
    @Transactional
    public Page<MemberResponse> getAllMembers(Pageable pageable) {
        return memberRepository.findAll(pageable).map(memberMapper::toResponse);
    }

    private Members getMemberOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(MEMBER_NOT_FOUND));
    }
}
