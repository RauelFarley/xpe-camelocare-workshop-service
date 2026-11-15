package br.com.rfsoft.camelocare.workshop.repository;

import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface WorkshopRepository extends JpaRepository<Workshop, Long> {

    @Override
    @EntityGraph(attributePaths = {"workingDays", "services"})
    Optional<Workshop> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"workingDays", "services"})
    List<Workshop> findAll();

    boolean existsByCnpj(String cnpj);

    boolean existsByEmail(String email);

    Optional<Workshop> findByCnpj(String cnpj);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Workshop> findOneById(Long id);
}
