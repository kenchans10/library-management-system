package com.assessment.library.controller;

import com.assessment.library.dto.MemberRequest;
import com.assessment.library.dto.MemberResponse;
import com.assessment.library.dto.MemberUpdateRequest;
import com.assessment.library.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/members")
@Tag(name = "Member Records", description = "Operations for managing member information")
public class MemberController {

    private final MemberService memberService;

    // Create
    @Operation(summary = "Create a new member")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Member created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid member data"),
            @ApiResponse(responseCode = "409", description = "Member record already exists")
    })
    @PostMapping
    public ResponseEntity<MemberResponse> createMember(@RequestBody @Valid MemberRequest request) {
        MemberResponse response = memberService.createMember(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Update
    @Operation(summary = "Update an existing member")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Member updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid member data"),
            @ApiResponse(responseCode = "404", description = "Member record not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<MemberResponse> updateMember(
            @PathVariable Long id,
            @RequestBody @Valid MemberUpdateRequest request) {
        return ResponseEntity.ok(memberService.updateMember(id, request));
    }

    // Delete
    @Operation(summary = "Delete an existing member",
            description = "Member having active loans cannot be deleted." )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Member deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Member not found"),
            @ApiResponse(responseCode = "409", description = "Member cannot be deleted while they have active loans"),

    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMember(@PathVariable Long id) {
        memberService.deleteMember(id);
        return ResponseEntity.noContent().build();
    }

    // Get one
    @Operation(summary = "Search for members",
            description = "Searches for members by email or ID." )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Members retrieved successfully")
    })
    @GetMapping("/search")
    public Page<MemberResponse> getMember(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String id, Pageable pageable
    ) {
        return memberService.searchMembers(email, id, pageable);
    }

    // List all
    @Operation(summary = "Get all the members",
            description = "Lists all the members in the library." )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Members retrieved successfully")
    })
    @GetMapping
    public Page<MemberResponse> getAllMembers(Pageable pageable) {
        return memberService.getAllMembers(pageable);
    }

}
