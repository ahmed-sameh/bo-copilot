package com.bo.request.client;

import com.bo.common.security.Role;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "auth-service", configuration = AuthServiceFeignConfig.class)
public interface AuthServiceClient {

    /** Users with the given role and active flag, sorted by username. */
    @GetMapping("/api/users")
    List<AuthUser> getUsers(@RequestParam("role") Role role, @RequestParam("active") boolean active);
}
