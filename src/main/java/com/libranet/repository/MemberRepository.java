package com.libranet.repository;

import com.libranet.model.Member;
import com.libranet.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByUsername(String username);

    Optional<Member> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<Member> findByRole(Role role);

    List<Member> findByActive(boolean active);

    long countByActive(boolean active);
}
