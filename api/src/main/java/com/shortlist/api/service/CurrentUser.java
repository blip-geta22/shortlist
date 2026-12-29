package com.shortlist.api.service;

import com.shortlist.api.domain.UserAccount;
import com.shortlist.api.repository.UserAccountRepository;
import com.shortlist.api.web.NotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class CurrentUser {
    private final UserAccountRepository users;
    public CurrentUser(UserAccountRepository users) { this.users = users; }
    public UserAccount require(Authentication auth) {
        return users.findByEmail(auth.getName())
            .orElseThrow(() -> new NotFoundException("user not found"));
    }
}
