package com.quickbite.deliveryservice;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DeliveryController {

    @GetMapping("/api/delivery/ping")
    public Map<String, String> ping() {
        return Map.of("service", "delivery-service", "status", "UP");
    }
}
