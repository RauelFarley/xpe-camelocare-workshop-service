package br.com.rfsoft.camelocare.workshop.entity;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Entity
@Table(name = "workshop_service", uniqueConstraints = @UniqueConstraint(
        name = "uq_workshop_service_workshop_type", columnNames = {"workshop_id", "type"}))
@Getter
public class WorkshopService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workshop_id", nullable = false)
    private Workshop workshop;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 8)
    private ServiceType type;

    @Setter
    @Column(name = "revision_interval_days")
    private Integer revisionIntervalDays;

    @Setter
    @Column(name = "active", nullable = false)
    private Boolean active;

    protected WorkshopService() {
    }

    public WorkshopService(Workshop workshop, ServiceType type, Integer revisionIntervalDays, Boolean active) {
        this.workshop = Objects.requireNonNull(workshop, "workshop");
        this.type = Objects.requireNonNull(type, "type");
        this.revisionIntervalDays = revisionIntervalDays;
        this.active = Objects.requireNonNull(active, "active");
        workshop.registerService(this);
    }
}
