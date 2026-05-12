package com.libranet.controller;

import com.libranet.dto.ApiResponse;
import com.libranet.dto.MemberDTO;
import com.libranet.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class MemberController {

    private final MemberService memberService;

    // GET /api/members
    @GetMapping
    public ResponseEntity<ApiResponse<List<MemberDTO>>> getAllMembers() {
        return ResponseEntity.ok(ApiResponse.success(memberService.getAllMembers()));
    }

    // GET /api/members/{id}
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MemberDTO>> getMember(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(memberService.getMemberById(id)));
    }

    // POST /api/members
    @PostMapping
    public ResponseEntity<ApiResponse<MemberDTO>> createMember(@Valid @RequestBody MemberDTO dto) {
        MemberDTO created = memberService.createMember(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Member registered successfully"));
    }

    // PUT /api/members/{id}
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MemberDTO>> updateMember(
            @PathVariable Long id, @Valid @RequestBody MemberDTO dto) {
        return ResponseEntity.ok(
                ApiResponse.success(memberService.updateMember(id, dto), "Member updated"));
    }

    // PUT /api/members/{id}/toggle
    @PutMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse<MemberDTO>> toggleActive(@PathVariable Long id) {
        MemberDTO dto = memberService.toggleActive(id);
        String status = dto.isActive() ? "activated" : "deactivated";
        return ResponseEntity.ok(ApiResponse.success(dto, "Member " + status));
    }

    // DELETE /api/members/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMember(@PathVariable Long id) {
        memberService.deleteMember(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Member deleted"));
    }
}
