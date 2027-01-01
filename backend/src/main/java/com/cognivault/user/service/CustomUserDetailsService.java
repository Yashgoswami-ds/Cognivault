package com.cognivault.user.service;

import com.cognivault.user.entity.User;
import com.cognivault.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new UsernameNotFoundException("User not found")
            );

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getEmail())
            .password(user.getPassword())
            .disabled(!user.isEnabled())
            .authorities(
                user.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role.getName()
                    ))
                    .toList()
            )
            .build();
    }
}