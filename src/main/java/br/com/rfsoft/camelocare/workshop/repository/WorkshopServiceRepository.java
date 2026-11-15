package br.com.rfsoft.camelocare.workshop.repository;

import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkshopServiceRepository extends JpaRepository<WorkshopService, Long> {

    List<WorkshopService> findByWorkshopId(Long workshopId);

    boolean existsByWorkshopIdAndType(Long workshopId, ServiceType type);
}
