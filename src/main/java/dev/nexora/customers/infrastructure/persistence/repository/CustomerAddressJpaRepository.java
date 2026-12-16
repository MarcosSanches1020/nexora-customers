package dev.nexora.customers.infrastructure.persistence.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.nexora.customers.infrastructure.persistence.entity.CustomerAddressEntity;

interface CustomerAddressJpaRepository extends JpaRepository<CustomerAddressEntity, UUID> {

    Optional<CustomerAddressEntity> findByCustomerIdAndAddressType(UUID customerId, String addressType);
}
