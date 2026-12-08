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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberService")
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private BorrowRecordRepository borrowRecordRepository;

    @Mock
    private MemberMapper memberMapper;

    @InjectMocks
    private MemberService memberService;

    private Members member;
    private MemberRequest memberRequest;
    private MemberResponse memberResponse;

    @BeforeEach
    void setUp() {
        member = new Members();
        member.setId(1L);
        member.setName("Alice Smith");
        member.setEmail("alice@example.com");
        member.setActive(true);

        memberRequest = new MemberRequest("Alice Smith", "alice@example.com", true);
        memberResponse = new MemberResponse(1L, "Alice Smith", "alice@example.com", true);
    }

    @Nested
    @DisplayName("createMember")
    class CreateMember {

        @Test
        @DisplayName("saves and returns a new member")
        void createMember_success() {
            when(memberRepository.save(any(Members.class))).thenReturn(member);
            when(memberMapper.toResponse(member)).thenReturn(memberResponse);

            MemberResponse result = memberService.createMember(memberRequest);

            assertThat(result).isEqualTo(memberResponse);
            ArgumentCaptor<Members> captor = ArgumentCaptor.forClass(Members.class);
            verify(memberRepository).save(captor.capture());
            assertThat(captor.getValue().getEmail()).isEqualTo("alice@example.com");
            assertThat(captor.getValue().getActive()).isTrue();
        }
    }

    @Nested
    @DisplayName("updateMember")
    class UpdateMember {

        @Test
        @DisplayName("updates and returns the member")
        void updateMember_success() {
            MemberUpdateRequest updateRequest = new MemberUpdateRequest("Alice Updated", "alice.new@example.com");
            Members updated = new Members();
            updated.setId(1L);
            updated.setName("Alice Updated");
            updated.setEmail("alice.new@example.com");
            updated.setActive(true);
            MemberResponse updatedResponse = new MemberResponse(1L, "Alice Updated", "alice.new@example.com", true);

            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(memberRepository.save(any(Members.class))).thenReturn(updated);
            when(memberMapper.toResponse(updated)).thenReturn(updatedResponse);

            MemberResponse result = memberService.updateMember(1L, updateRequest);

            assertThat(result.name()).isEqualTo("Alice Updated");
            assertThat(result.email()).isEqualTo("alice.new@example.com");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when member does not exist")
        void updateMember_notFound_throws() {
            MemberUpdateRequest updateRequest = new MemberUpdateRequest("Alice", "alice@example.com");
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.updateMember(99L, updateRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Member record not found");
        }
    }

    @Nested
    @DisplayName("deleteMember")
    class DeleteMember {

        @Test
        @DisplayName("deletes a member when no active loans exist")
        void deleteMember_success() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(borrowRecordRepository.existsByMemberIdAndStatusIn(eq(1L), any())).thenReturn(false);

            memberService.deleteMember(1L);

            verify(memberRepository).delete(member);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when member does not exist")
        void deleteMember_notFound_throws() {
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.deleteMember(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Member record not found");

            verify(memberRepository, never()).delete(any(Members.class));
        }

        @Test
        @DisplayName("throws ConflictException when member has unreturned books")
        void deleteMember_activeLoans_throws() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(borrowRecordRepository.existsByMemberIdAndStatusIn(
                    eq(1L), eq(List.of(BorrowStatus.BORROWED)))).thenReturn(true);

            assertThatThrownBy(() -> memberService.deleteMember(1L))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("Member has unreturned books");

            verify(memberRepository, never()).delete(any(Members.class));
        }
    }

    @Nested
    @DisplayName("searchMembers")
    class SearchMembers {

        @Test
        @DisplayName("returns empty page when no search parameters given")
        void searchMembers_noParams_returnsEmpty() {
            Pageable pageable = PageRequest.of(0, 10);

            Page<MemberResponse> result = memberService.searchMembers(null, null, pageable);

            assertThat(result.isEmpty()).isTrue();
            verify(memberRepository, never()).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        @DisplayName("searches by email when email is provided")
        void searchMembers_byEmail_delegatesToRepository() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Members> page = new PageImpl<>(List.of(member));
            when(memberRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
            when(memberMapper.toResponse(member)).thenReturn(memberResponse);

            Page<MemberResponse> result = memberService.searchMembers("alice@example.com", null, pageable);

            assertThat(result.getContent()).containsExactly(memberResponse);
        }

        @Test
        @DisplayName("searches by id when id is provided")
        void searchMembers_byId_delegatesToRepository() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Members> page = new PageImpl<>(List.of(member));
            when(memberRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
            when(memberMapper.toResponse(member)).thenReturn(memberResponse);

            Page<MemberResponse> result = memberService.searchMembers(null, "1", pageable);

            assertThat(result.getContent()).containsExactly(memberResponse);
        }
    }

    @Nested
    @DisplayName("getAllMembers")
    class GetAllMembers {

        @Test
        @DisplayName("returns a page of all members")
        void getAllMembers_returnsPage() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Members> membersPage = new PageImpl<>(List.of(member));
            when(memberRepository.findAll(pageable)).thenReturn(membersPage);
            when(memberMapper.toResponse(member)).thenReturn(memberResponse);

            Page<MemberResponse> result = memberService.getAllMembers(pageable);

            assertThat(result.getContent()).containsExactly(memberResponse);
        }
    }
}
