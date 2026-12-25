package com.homework.finance.user.service;

import com.homework.finance.user.dto.UserDetailsDto;
import com.homework.finance.user.entity.User;
import com.homework.finance.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetailsDto loadUserByUsername(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        return new UserDetailsDto(user.getId(), user.getDepartmentId(), user.getEmail(),
                user.getPasswordHash(), user.getRole());
    }
}
