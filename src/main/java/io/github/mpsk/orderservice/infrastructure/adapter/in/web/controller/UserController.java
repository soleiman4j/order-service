package io.github.mpsk.orderservice.infrastructure.adapter.in.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

    @RestController
    public class UserController {

        @GetMapping("/public/hello")
        public String publicEndpoint() {
            return "Public endpoint";
        }

        @GetMapping("/api/hello")
        public String protectedEndpoint() {
            return "Valid JWT required";
        }
    }