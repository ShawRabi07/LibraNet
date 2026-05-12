package com.libranet.service;

import com.libranet.dto.MemberDTO;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.Member;
import com.libranet.model.Role;
import com.libranet.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberService Unit Tests")
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private MemberService memberService;

    private Member sampleMember;

    @BeforeEach
    void setUp() {
        sampleMember = Member.builder()
                .id(1L)
                .username("alice")
                .password("$2a$12$encoded")
                .email("alice@example.com")
                .fullName("Alice Sharma")
                .phone("9000000003")
                .role(Role.MEMBER)
                .active(true)
                .build();
    }

    @Nested
    @DisplayName("Read operations")
    class ReadTests {

        @Test
        @DisplayName("getAllMembers returns list of DTOs")
        void getAllMembers_returnsList() {
            when(memberRepository.findAll()).thenReturn(List.of(sampleMember));

            List<MemberDTO> result = memberService.getAllMembers();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getUsername()).isEqualTo("alice");
            assertThat(result.get(0).getPassword()).isNull(); // password not exposed
        }

        @Test
        @DisplayName("getMemberById returns DTO when exists")
        void getMemberById_existingId_returnsDTO() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));

            MemberDTO result = memberService.getMemberById(1L);

            assertThat(result.getUsername()).isEqualTo("alice");
            assertThat(result.getRole()).isEqualTo(Role.MEMBER);
        }

        @Test
        @DisplayName("getMemberById throws when not found")
        void getMemberById_nonExisting_throwsException() {
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> memberService.getMemberById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("getMemberByUsername returns DTO")
        void getMemberByUsername_existing_returnsDTO() {
            when(memberRepository.findByUsername("alice")).thenReturn(Optional.of(sampleMember));

            MemberDTO result = memberService.getMemberByUsername("alice");

            assertThat(result.getEmail()).isEqualTo("alice@example.com");
        }
    }

    @Nested
    @DisplayName("Create operations")
    class CreateTests {

        @Test
        @DisplayName("createMember saves with encoded password")
        void createMember_validDTO_savesAndEncodes() {
            MemberDTO dto = MemberDTO.builder()
                    .username("newuser")
                    .password("secret123")
                    .email("new@example.com")
                    .fullName("New User")
                    .build();

            when(memberRepository.existsByUsername("newuser")).thenReturn(false);
            when(memberRepository.existsByEmail("new@example.com")).thenReturn(false);
            when(passwordEncoder.encode("secret123")).thenReturn("$2a$12$encoded");
            when(memberRepository.save(any(Member.class))).thenReturn(sampleMember);

            MemberDTO result = memberService.createMember(dto);

            assertThat(result).isNotNull();
            verify(passwordEncoder).encode("secret123");
            verify(memberRepository).save(any(Member.class));
        }

        @Test
        @DisplayName("createMember throws on duplicate username")
        void createMember_duplicateUsername_throwsException() {
            MemberDTO dto = MemberDTO.builder()
                    .username("alice")
                    .email("other@example.com")
                    .build();
            when(memberRepository.existsByUsername("alice")).thenReturn(true);

            assertThatThrownBy(() -> memberService.createMember(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Username already taken");
        }

        @Test
        @DisplayName("createMember throws on duplicate email")
        void createMember_duplicateEmail_throwsException() {
            MemberDTO dto = MemberDTO.builder()
                    .username("unique")
                    .email("alice@example.com")
                    .build();
            when(memberRepository.existsByUsername("unique")).thenReturn(false);
            when(memberRepository.existsByEmail("alice@example.com")).thenReturn(true);

            assertThatThrownBy(() -> memberService.createMember(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Email already registered");
        }
    }

    @Nested
    @DisplayName("Toggle active")
    class ToggleTests {

        @Test
        @DisplayName("toggleActive flips active state")
        void toggleActive_activeMember_deactivates() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));
            when(memberRepository.save(any(Member.class))).thenReturn(sampleMember);

            memberService.toggleActive(1L);

            assertThat(sampleMember.isActive()).isFalse();
            verify(memberRepository).save(sampleMember);
        }
    }

    @Nested
    @DisplayName("Delete operations")
    class DeleteTests {

        @Test
        @DisplayName("deleteMember removes existing member")
        void deleteMember_existingId_deletes() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));

            memberService.deleteMember(1L);

            verify(memberRepository).delete(sampleMember);
        }
    }
}
