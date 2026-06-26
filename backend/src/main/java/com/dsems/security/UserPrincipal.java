package com.dsems.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import java.util.Collection;

@Getter
public class UserPrincipal extends org.springframework.security.core.userdetails.User {
    private final Long id;

    public UserPrincipal(Long id, String username, String password, boolean enabled,
                         Collection<? extends GrantedAuthority> authorities) {
        super(username, password, enabled, true, true, true, authorities);
        this.id = id;
    }
}
