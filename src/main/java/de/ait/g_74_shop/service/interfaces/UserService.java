package de.ait.g_74_shop.service.interfaces;

import de.ait.g_74_shop.dto.user.UserRegistrationDto;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    void register(UserRegistrationDto registrationDto);
}
