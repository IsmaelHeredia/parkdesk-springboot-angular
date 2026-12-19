package com.parking.identity.application.port;

import com.parking.identity.domain.model.AdminUser;

public interface TokenIssuer {
    IssuedToken issue(AdminUser user);
}
