package dev.nexora.customers.infrastructure.persistence.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.nexora.customers.infrastructure.persistence.entity.CustomerEntity;

interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {

    boolean existsByKeycloakSubject(UUID keycloakSubject);

    Optional<CustomerEntity> findByKeycloakSubject(UUID keycloakSubject);
}
