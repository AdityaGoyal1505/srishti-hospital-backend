package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.CreateHomeNursingRequest;
import com.example.Hospital.DTO.request.UpdateHomeNursingRequestStatusRequest;
import com.example.Hospital.DTO.response.HomeNursingRequestResponse;
import com.example.Hospital.Service.HomeNursingRequestService;
import com.example.Hospital.model.enums.HomeNursingRequestStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/home-nursing-requests")
public class HomeNursingRequestController {

    private final HomeNursingRequestService requestService;

    public HomeNursingRequestController(HomeNursingRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public HomeNursingRequestResponse createRequest(@Valid @RequestBody CreateHomeNursingRequest request) {
        return requestService.createRequest(request);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<HomeNursingRequestResponse> getMyRequests() {
        return requestService.getMyRequests();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public Page<HomeNursingRequestResponse> getAllRequests(
            @RequestParam(required = false) HomeNursingRequestStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return requestService.getAllRequests(status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public HomeNursingRequestResponse getRequestById(@PathVariable Long id) {
        return requestService.getRequestById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public HomeNursingRequestResponse updateStatus(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateHomeNursingRequestStatusRequest request) {
        return requestService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTION')")
    public void deleteRequest(@PathVariable Long id) {
        requestService.deleteRequest(id);
    }
}
