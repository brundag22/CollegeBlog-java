package com.college.blog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Single-table user: role-specific columns are nullable and only filled for
 * that role (students: usn/branch/semester, teachers: department).
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, length = 255)
    private String password; // BCrypt hash for new users; legacy plaintext is re-hashed on first login

    @Column(nullable = false)
    private String role; // TEACHER, STUDENT or ADMIN

    private String fullName;

    @Column(unique = true)
    private String email;

    private boolean enabled = true;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Student-only fields
    @Column(unique = true)
    private String usn;

    private String branch;
    private Integer semester;

    // Teacher-only field
    private String department;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getUsn() { return usn; }
    public void setUsn(String usn) { this.usn = usn; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    public Integer getSemester() { return semester; }
    public void setSemester(Integer semester) { this.semester = semester; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}
