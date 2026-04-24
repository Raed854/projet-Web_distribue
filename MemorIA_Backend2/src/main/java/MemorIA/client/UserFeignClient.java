package MemorIA.client;

import MemorIA.dto.UserSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "MemorIA-backend", path = "/api/users/internal")
public interface UserFeignClient {

    @GetMapping("/{id}")
    UserSummaryDTO findById(@PathVariable("id") Long id);
}
