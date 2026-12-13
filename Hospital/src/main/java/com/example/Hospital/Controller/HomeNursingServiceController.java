package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.CreateHomeNursingServiceRequest;
import com.example.Hospital.DTO.request.UpdateHomeNursingServiceRequest;
import com.example.Hospital.DTO.response.HomeNursingServiceResponse;
import com.example.Hospital.Service.HomeNursingServiceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/home-nursing-services")
public class HomeNursingServiceController {

    private final HomeNursingServiceService service;

    public HomeNursingServiceController(HomeNursingServiceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public HomeNursingServiceResponse createService(@Valid @RequestBody CreateHomeNursingServiceRequest request) {
        return service.createService(request);
    }

    @GetMapping
    public List<HomeNursingServiceResponse> getServices(@RequestParam(defaultValue = "true") boolean activeOnly) {
        return service.getServices(activeOnly);
    }

    @GetMapping("/{id}")
    public HomeNursingServiceResponse getServiceById(@PathVariable Long id) {
        return service.getServiceById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public HomeNursingServiceResponse updateService(@PathVariable Long id,
                                                      @Valid @RequestBody UpdateHomeNursingServiceRequest request) {
        return service.updateService(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public HomeNursingServiceResponse updateServiceStatus(@PathVariable Long id, @RequestParam boolean active) {
        return service.updateServiceStatus(id, active);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public void deleteService(@PathVariable Long id) {
        service.deleteService(id);
    }
}
