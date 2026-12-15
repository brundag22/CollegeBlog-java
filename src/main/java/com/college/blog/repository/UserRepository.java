package com.college.blog.repository;

import com.college.blog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByUsn(String usn);
    boolean existsByEmail(String email);
    boolean existsByUsn(String usn);
    boolean existsByUsername(String username);
    List<User> findByRole(String role);
}
