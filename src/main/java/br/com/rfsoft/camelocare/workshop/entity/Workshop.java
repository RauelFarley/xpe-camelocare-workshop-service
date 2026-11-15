package br.com.rfsoft.camelocare.workshop.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "workshop")
@Getter
public class Workshop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Setter
    @Column(name = "name", nullable = false)
    private String name;

    @Setter
    @Column(name = "cnpj", nullable = false, unique = true, length = 14)
    private String cnpj;

    @Setter
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Setter
    @Column(name = "phone")
    private String phone;

    @Setter
    @Column(name = "zip_code", nullable = false, length = 8)
    private String zipCode;

    @Setter
    @Column(name = "street", nullable = false)
    private String street;

    @Setter
    @Column(name = "number", nullable = false)
    private String number;

    @Setter
    @Column(name = "neighborhood", nullable = false)
    private String neighborhood;

    @Setter
    @Column(name = "city", nullable = false)
    private String city;

    @Setter
    @Column(name = "state", nullable = false, length = 2)
    private String state;

    @Setter
    @Column(name = "daily_capacity", nullable = false)
    private Integer dailyCapacity;

    @Setter
    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ElementCollection
    @CollectionTable(name = "workshop_working_day",
            joinColumns = @JoinColumn(name = "workshop_id", nullable = false),
            uniqueConstraints = @UniqueConstraint(name = "pk_workshop_working_day",
                    columnNames = {"workshop_id", "day_of_week"}))
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 9)
    private Set<DayOfWeek> workingDays = new HashSet<>();

    @OneToMany(mappedBy = "workshop")
    private Set<WorkshopService> services = new HashSet<>();

    public Set<WorkshopService> getServices() {
        return Collections.unmodifiableSet(services);
    }

    void registerService(WorkshopService service) {
        services.add(service);
    }

    public void removeService(WorkshopService service) {
        services.remove(service);
    }

    @PrePersist
    private void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    private void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
