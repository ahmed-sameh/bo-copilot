package com.bo.request.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "auth-service", configuration = AuthTokenFeignConfig.class)
public interface AuthServiceClient {

    /** Active CHECKER users, sorted by username. Needs the users:read scope. */
    @GetMapping("/api/users/checkers")
    List<AuthUser> getCheckers();
}
