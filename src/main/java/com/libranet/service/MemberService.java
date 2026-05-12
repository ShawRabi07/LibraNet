package com.libranet.service;

import com.libranet.dto.MemberDTO;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.Member;
import com.libranet.model.Role;
import com.libranet.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // ── Read ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<MemberDTO> getAllMembers() {
        return memberRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MemberDTO getMemberById(Long id) {
        return toDTO(findMemberOrThrow(id));
    }

    @Transactional(readOnly = true)
    public MemberDTO getMemberByUsername(String username) {
        Member member = memberRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + username));
        return toDTO(member);
    }

    // ── Create ─────────────────────────────────────────────────────────────

    public MemberDTO createMember(MemberDTO dto) {
        if (memberRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Username already taken: " + dto.getUsername());
        }
        if (memberRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email already registered: " + dto.getEmail());
        }

        Member member = Member.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .email(dto.getEmail())
                .fullName(dto.getFullName())
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .role(dto.getRole() != null ? dto.getRole() : Role.MEMBER)
                .active(true)
                .build();

        Member saved = memberRepository.save(member);
        log.info("Member registered: {} ({})", saved.getUsername(), saved.getRole());
        return toDTO(saved);
    }

    // ── Update ─────────────────────────────────────────────────────────────

    public MemberDTO updateMember(Long id, MemberDTO dto) {
        Member member = findMemberOrThrow(id);

        member.setFullName(dto.getFullName());
        member.setEmail(dto.getEmail());
        member.setPhone(dto.getPhone());
        member.setAddress(dto.getAddress());

        // Only update password if a new one is provided
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            member.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        log.info("Member updated: id={}", id);
        return toDTO(memberRepository.save(member));
    }

    // ── Activate / Deactivate ──────────────────────────────────────────────

    public MemberDTO toggleActive(Long id) {
        Member member = findMemberOrThrow(id);
        member.setActive(!member.isActive());
        log.info("Member {} is now {}", member.getUsername(),
                member.isActive() ? "ACTIVE" : "INACTIVE");
        return toDTO(memberRepository.save(member));
    }

    // ── Delete ─────────────────────────────────────────────────────────────

    public void deleteMember(Long id) {
        memberRepository.delete(findMemberOrThrow(id));
        log.info("Member deleted: id={}", id);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    public Member findMemberOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member", id));
    }

    public MemberDTO toDTO(Member member) {
        return MemberDTO.builder()
                .id(member.getId())
                .username(member.getUsername())
                .email(member.getEmail())
                .fullName(member.getFullName())
                .phone(member.getPhone())
                .address(member.getAddress())
                .role(member.getRole())
                .active(member.isActive())
                .membershipDate(member.getMembershipDate())
                .build();
        // Note: password is intentionally NOT mapped to DTO
    }
}
