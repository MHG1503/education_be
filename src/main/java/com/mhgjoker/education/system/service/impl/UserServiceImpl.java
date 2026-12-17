package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.response.user.UserResponse;
import com.mhgjoker.education.system.entity.PaginatedResponse;
import com.mhgjoker.education.system.entity.UserEntity;
import com.mhgjoker.education.system.mapper.UserMapper;
import com.mhgjoker.education.system.repository.UserRepository;
import com.mhgjoker.education.system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserUtils currentUserUtils;

    @Override
    public PaginatedResponse<UserResponse> list(Long id, String fullname, String username, String email, String keyword, String role, Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequest.of(pageNum,pageSize);
        if(!StringUtils.hasText(fullname)){
            fullname = null;
        }
        if(!StringUtils.hasText(username)){
            username = null;
        }
        if(!StringUtils.hasText(email)){
            email = null;
        }

        keyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        role = StringUtils.hasText(role) ? role.trim() : null;

        UserEntity currentUser = currentUserUtils.getCurrentUser();
        boolean teacher = currentUser != null && currentUser.getRole() != null
                && "TEACHER".equals(currentUser.getRole().getName());
        var rs = teacher
                ? userRepository.searchStudentsVisibleForTeacher(currentUser.getId(), id, fullname, username, email, keyword, role, pageable)
                : userRepository.search(id, fullname, username, email, keyword, role, pageable);

        return new PaginatedResponse<>(
                rs.getContent().stream().map(userMapper::entityToResponse).toList(),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    public UserResponse detail(Long id) {
        return userMapper.entityToResponse(userRepository.findById(id).orElse(null));
    }

    @Override
    public UserResponse saveOrUpdate(UserEntity userEntity) {
        return userMapper.entityToResponse(userRepository.save(userEntity));
    }

    @Override
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        if(userRepository.existsById(id)){
            userRepository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }

    @Override
    @Transactional
    public void changePassword(UserEntity user, String currentPassword, String newPassword) {
        if (user == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
