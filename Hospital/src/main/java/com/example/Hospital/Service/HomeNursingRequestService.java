package com.example.Hospital.Service;

import com.example.Hospital.Config.CurrentUser;
import com.example.Hospital.DTO.request.CreateHomeNursingRequest;
import com.example.Hospital.DTO.request.UpdateHomeNursingRequestStatusRequest;
import com.example.Hospital.DTO.response.HomeNursingRequestResponse;
import com.example.Hospital.Repository.HomeNursingRequestRepository;
import com.example.Hospital.Repository.HomeNursingServiceRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.HomeNursingRequest;
import com.example.Hospital.model.HomeNursingService;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.HomeNursingRequestStatus;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.example.Hospital.model.enums.HomeNursingRequestStatus.*;

@Service
public class HomeNursingRequestService {

    private static final Map<HomeNursingRequestStatus, Set<HomeNursingRequestStatus>> ALLOWED_TRANSITIONS = Map.of(
            PENDING, Set.of(CONFIRMED, CANCELLED),
            CONFIRMED, Set.of(COMPLETED, CANCELLED),
            COMPLETED, Set.of(),
            CANCELLED, Set.of()
    );

    private final HomeNursingRequestRepository requestRepository;
    private final HomeNursingServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final NotificationHelper notificationHelper;

    public HomeNursingRequestService(HomeNursingRequestRepository requestRepository,
                                     HomeNursingServiceRepository serviceRepository,
                                     UserRepository userRepository,
                                     NotificationHelper notificationHelper) {
        this.requestRepository = requestRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
        this.notificationHelper = notificationHelper;
    }

    @Transactional
    public HomeNursingRequestResponse createRequest(CreateHomeNursingRequest dto) {
        Long userId = CurrentUser.id();
        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Active user not found"));

        HomeNursingService service = serviceRepository.findById(dto.serviceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Home nursing service not found"));

        if (!service.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected home nursing service is currently unavailable");
        }

        HomeNursingRequest entity = new HomeNursingRequest();
        entity.setService(service);
        entity.setUser(user);
        entity.setAddress(dto.address().trim());
        entity.setPreferredDate(dto.preferredDate());
        entity.setPreferredTimeSlot(clean(dto.preferredTimeSlot()));
        entity.setStatus(PENDING);

        HomeNursingRequest saved = requestRepository.save(entity);
        notificationHelper.notifyRoles(
                List.of(UserRole.ADMIN),
                null,
                "New home nursing request",
                "Patient " + user.getName() + " requested " + service.getName() + " (PENDING).",
                NotificationType.GENERAL
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<HomeNursingRequestResponse> getMyRequests() {
        Long userId = CurrentUser.id();
        return requestRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<HomeNursingRequestResponse> getAllRequests(HomeNursingRequestStatus status, Pageable pageable) {
        Page<HomeNursingRequest> page = (status != null)
                ? requestRepository.findByStatus(status, pageable)
                : requestRepository.findAll(pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public HomeNursingRequestResponse getRequestById(Long id) {
        HomeNursingRequest entity = findRequest(id);
        boolean isOwner = entity.getUser().getId().equals(CurrentUser.id());
        if (!CurrentUser.isStaff() && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this home nursing request");
        }
        return toResponse(entity);
    }

    @Transactional
    public HomeNursingRequestResponse updateStatus(Long id, UpdateHomeNursingRequestStatusRequest dto) {
        HomeNursingRequest entity = findRequest(id);
        HomeNursingRequestStatus next = dto.status();

        Set<HomeNursingRequestStatus> allowed = ALLOWED_TRANSITIONS.get(entity.getStatus());
        if (allowed == null || !allowed.contains(next)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot change request status from " + entity.getStatus() + " to " + next
            );
        }

        entity.setStatus(next);
        HomeNursingRequest saved = requestRepository.save(entity);
        notificationHelper.notifyUser(
                saved.getUser().getId(),
                "Home nursing request updated",
                "Your home nursing request for " + saved.getService().getName() + " is now " + next + ".",
                NotificationType.GENERAL
        );
        return toResponse(saved);
    }

    @Transactional
    public void deleteRequest(Long id) {
        HomeNursingRequest entity = findRequest(id);
        requestRepository.delete(entity);
    }

    private HomeNursingRequest findRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Home nursing request not found"));
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private HomeNursingRequestResponse toResponse(HomeNursingRequest entity) {
        HomeNursingService service = entity.getService();
        User user = entity.getUser();

        return new HomeNursingRequestResponse(
                entity.getId(),
                new HomeNursingRequestResponse.ServiceSummary(
                        service.getId(),
                        service.getName(),
                        service.getPrice()
                ),
                new HomeNursingRequestResponse.UserSummary(
                        user.getId(),
                        user.getName(),
                        user.getPhone(),
                        user.getEmail()
                ),
                entity.getAddress(),
                entity.getPreferredDate(),
                entity.getPreferredTimeSlot(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
