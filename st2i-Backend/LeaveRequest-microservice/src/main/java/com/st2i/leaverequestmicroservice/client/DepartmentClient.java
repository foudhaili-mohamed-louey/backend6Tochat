package com.st2i.leaverequestmicroservice.client;

import com.st2i.leaverequestmicroservice.dto.client.DepartmentResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "department-microservice")
public interface DepartmentClient {

    @GetMapping("/api/departments/{id}")
    DepartmentResponseDTO getDepartmentById(@PathVariable("id") Long id);

    @GetMapping("/api/departments/code/{code}")
    DepartmentResponseDTO getDepartmentByCode(@PathVariable("code") String code);
}