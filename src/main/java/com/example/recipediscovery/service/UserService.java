package com.example.recipediscovery.service;

import com.example.recipediscovery.model.User;
import com.example.recipediscovery.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Lấy danh sách user phân trang
    public Page<User> getUsers(int page) {
        return getUsers(page, null);
    }

    public Page<User> getUsers(int page, String status) {
        Pageable pageable = PageRequest.of(page, 10);
        if (status != null && !status.isBlank()) {
            return userRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        }
        return userRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    // Tạo user mới
    public User createUser(User u) {

        if (userRepository.existsByEmail(u.getEmail())) {
            throw new RuntimeException("Email đã tồn tại!");
        }

        // 🔥 Lưu mật khẩu thẳng (không mã hóa)
        return userRepository.save(u);
    }

    // Lấy theo id
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user"));
    }

    // Update user
    public User updateUser(Long id, User req) {

        User u = getById(id);

        u.setFullName(req.getFullName());
        u.setEmail(req.getEmail());
        u.setRole(req.getRole());
        u.setStatus(req.getStatus() == null || req.getStatus().isBlank() ? "ACTIVE" : req.getStatus());
        u.setAvatarUrl(req.getAvatarUrl());
        u.setNote(req.getNote());

        // 🔥 Chỉ cập nhật password nếu admin nhập vào
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            u.setPassword(req.getPassword()); // không mã hoá
        }

        return userRepository.save(u);
    }

    // Xóa user
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public User updateStatus(Long id, String status, String note) {
        if (!java.util.Set.of("ACTIVE", "BLOCKED", "BANNED", "DISABLED").contains(status)) {
            throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ.");
        }

        User u = getById(id);
        u.setStatus(status);
        if (note != null) {
            u.setNote(note.trim().isEmpty() ? null : note.trim());
        }
        return userRepository.save(u);
    }

    public long countByStatus(String status) {
        return userRepository.countByStatus(status);
    }
}
