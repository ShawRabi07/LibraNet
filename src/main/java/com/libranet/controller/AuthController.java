package com.libranet.controller;

import com.libranet.dto.ApiResponse;
import com.libranet.dto.MemberDTO;
import com.libranet.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final MemberService memberService;

    /**
     * Returns the currently authenticated user's profile.
     * Called by the frontend on page load to check session state.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MemberDTO>> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Not authenticated"));
        }
        MemberDTO dto = memberService.getMemberByUsername(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(dto, "Authenticated as " + dto.getUsername()));
    }

    /**
     * Session check — 200 if logged in, 401 via security filter if not.
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<String>> status(Authentication authentication) {
        return ResponseEntity.ok(
                ApiResponse.success(authentication.getName(), "Session active"));
    }
}
