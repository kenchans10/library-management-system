package com.assessment.library.controller;

import com.assessment.library.dto.MemberRequest;
import com.assessment.library.dto.MemberResponse;
import com.assessment.library.dto.MemberUpdateRequest;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.GlobalExceptionHandler;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.service.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberController")
class MemberControllerTest {

    @Mock
    private MemberService memberService;

    @InjectMocks
    private MemberController memberController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private MemberResponse memberResponse;
    private MemberRequest validRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(memberController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();

        memberResponse = new MemberResponse(1L, "Alice Smith", "alice@example.com", true);
        validRequest = new MemberRequest("Alice Smith", "alice@example.com", true);
    }

    @Nested
    @DisplayName("POST /api/members")
    class CreateMember {

        @Test
        @DisplayName("returns 201 with the created member")
        void createMember_success() throws Exception {
            when(memberService.createMember(any(MemberRequest.class))).thenReturn(memberResponse);

            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.name").value("Alice Smith"))
                    .andExpect(jsonPath("$.email").value("alice@example.com"));
        }

        @Test
        @DisplayName("returns 400 when name is blank")
        void createMember_blankName_returns400() throws Exception {
            MemberRequest invalid = new MemberRequest("", "alice@example.com", true);

            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when email format is invalid")
        void createMember_invalidEmail_returns400() throws Exception {
            MemberRequest invalid = new MemberRequest("Alice", "not-an-email", true);

            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when active field is null")
        void createMember_nullActive_returns400() throws Exception {
            MemberRequest invalid = new MemberRequest("Alice", "alice@example.com", null);

            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /api/members/{id}")
    class UpdateMember {

        @Test
        @DisplayName("returns 200 with the updated member")
        void updateMember_success() throws Exception {
            MemberUpdateRequest updateRequest = new MemberUpdateRequest("Alice Updated", "alice.new@example.com");
            MemberResponse updated = new MemberResponse(1L, "Alice Updated", "alice.new@example.com", true);
            when(memberService.updateMember(eq(1L), any(MemberUpdateRequest.class))).thenReturn(updated);

            mockMvc.perform(put("/api/members/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Alice Updated"))
                    .andExpect(jsonPath("$.email").value("alice.new@example.com"));
        }

        @Test
        @DisplayName("returns 404 when member does not exist")
        void updateMember_notFound_returns404() throws Exception {
            MemberUpdateRequest updateRequest = new MemberUpdateRequest("Alice", "alice@example.com");
            when(memberService.updateMember(eq(99L), any(MemberUpdateRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Member record not found"));

            mockMvc.perform(put("/api/members/99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Member record not found"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/members/{id}")
    class DeleteMember {

        @Test
        @DisplayName("returns 204 on successful deletion")
        void deleteMember_success() throws Exception {
            doNothing().when(memberService).deleteMember(1L);

            mockMvc.perform(delete("/api/members/1"))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("returns 404 when member does not exist")
        void deleteMember_notFound_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Member record not found")).when(memberService).deleteMember(99L);

            mockMvc.perform(delete("/api/members/99"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 409 when member has unreturned books")
        void deleteMember_activeLoans_returns409() throws Exception {
            doThrow(new ConflictException("Member has unreturned books")).when(memberService).deleteMember(1L);

            mockMvc.perform(delete("/api/members/1"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Member has unreturned books"));
        }
    }

    @Nested
    @DisplayName("GET /api/members/search")
    class SearchMembers {

        @Test
        @DisplayName("returns 200 with results when email is provided")
        void searchMembers_byEmail_success() throws Exception {
            Page<MemberResponse> page = new PageImpl<>(List.of(memberResponse), PageRequest.of(0, 10), 1);
            when(memberService.searchMembers(eq("alice@example.com"), any(), any())).thenReturn(page);

            mockMvc.perform(get("/api/members/search").param("email", "alice@example.com"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].email").value("alice@example.com"));
        }

        @Test
        @DisplayName("returns 200 with empty content when no parameters given")
        void searchMembers_noParams_returnsEmpty() throws Exception {
            when(memberService.searchMembers(any(), any(), any())).thenReturn(Page.empty(PageRequest.of(0, 20)));

            mockMvc.perform(get("/api/members/search"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());
        }
    }

    @Nested
    @DisplayName("GET /api/members")
    class GetAllMembers {

        @Test
        @DisplayName("returns 200 with a page of all members")
        void getAllMembers_success() throws Exception {
            Page<MemberResponse> page = new PageImpl<>(List.of(memberResponse), PageRequest.of(0, 10), 1);
            when(memberService.getAllMembers(any())).thenReturn(page);

            mockMvc.perform(get("/api/members"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].name").value("Alice Smith"));
        }
    }
}
