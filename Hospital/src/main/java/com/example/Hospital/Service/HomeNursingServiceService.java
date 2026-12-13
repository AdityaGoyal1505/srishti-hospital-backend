package com.example.Hospital.Service;

import com.example.Hospital.DTO.request.CreateHomeNursingServiceRequest;
import com.example.Hospital.DTO.request.UpdateHomeNursingServiceRequest;
import com.example.Hospital.DTO.response.HomeNursingServiceResponse;
import com.example.Hospital.Repository.HomeNursingServiceRepository;
import com.example.Hospital.model.HomeNursingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class HomeNursingServiceService {

    private final HomeNursingServiceRepository repository;

    public HomeNursingServiceService(HomeNursingServiceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public HomeNursingServiceResponse createService(CreateHomeNursingServiceRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Home nursing service with this name already exists");
        }

        HomeNursingService service = new HomeNursingService();
        service.setName(name);
        service.setDescription(request.description().trim());
        service.setPrice(request.price());
        service.setActive(true);

        return toResponse(repository.save(service));
    }

    @Transactional(readOnly = true)
    public List<HomeNursingServiceResponse> getServices(boolean activeOnly) {
        List<HomeNursingService> services = activeOnly
                ? repository.findByActiveTrueOrderByIdAsc()
                : repository.findAllByOrderByIdAsc();
        return services.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public HomeNursingServiceResponse getServiceById(Long id) {
        return toResponse(findService(id));
    }

    @Transactional
    public HomeNursingServiceResponse updateService(Long id, UpdateHomeNursingServiceRequest request) {
        HomeNursingService service = findService(id);
        String name = request.name().trim();

        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Home nursing service with this name already exists");
        }

        service.setName(name);
        service.setDescription(request.description().trim());
        service.setPrice(request.price());

        return toResponse(repository.save(service));
    }

    @Transactional
    public HomeNursingServiceResponse updateServiceStatus(Long id, boolean active) {
        HomeNursingService service = findService(id);
        service.setActive(active);
        return toResponse(repository.save(service));
    }

    @Transactional
    public void deleteService(Long id) {
        HomeNursingService service = findService(id);
        repository.delete(service);
    }

    private HomeNursingService findService(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Home nursing service not found"));
    }

    private HomeNursingServiceResponse toResponse(HomeNursingService service) {
        return new HomeNursingServiceResponse(
                service.getId(),
                service.getName(),
                service.getDescription(),
                service.getPrice(),
                service.isActive(),
                service.getCreatedAt(),
                service.getUpdatedAt()
        );
    }
}
