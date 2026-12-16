package dev.nexora.customers.infrastructure.persistence.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import dev.nexora.customers.domain.model.Address;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.CustomerStatus;
import dev.nexora.customers.domain.model.Email;
import dev.nexora.customers.domain.model.MaskedCpf;
import dev.nexora.customers.domain.model.Money;
import dev.nexora.customers.domain.model.PersonalData;
import dev.nexora.customers.domain.model.ProtectedCpf;
import dev.nexora.customers.infrastructure.persistence.entity.CustomerAddressEntity;
import dev.nexora.customers.infrastructure.persistence.entity.CustomerEntity;

@Component
public class CustomerEntityMapper {

    public static final String RESIDENTIAL = "RESIDENTIAL";
    private static final String BRAZIL = "BR";

    public CustomerEntity toEntity(Customer customer, ProtectedCpf cpf) {
        PersonalData data = customer.personalData();
        return new CustomerEntity(customer.id(), customer.keycloakSubject(), cpf.blindIndex(), cpf.ciphertext(),
                customer.cpf().lastFive(), data.fullName(), data.birthDate(), customer.email().value(), data.phone(),
                customer.status().name(), data.monthlyIncome().amountCents(), data.monthlyIncome().currency(),
                customer.createdAt());
    }

    public CustomerAddressEntity toResidentialAddressEntity(Customer customer) {
        Address address = customer.personalData().residentialAddress();
        return new CustomerAddressEntity(UUID.randomUUID(), customer.id(), RESIDENTIAL, address.zipCode(),
                address.street(), address.number(), address.complement(), address.district(), address.city(),
                address.state(), BRAZIL);
    }

    public Customer toDomain(CustomerEntity customer, CustomerAddressEntity address) {
        PersonalData data = new PersonalData(customer.getFullName(), customer.getBirthDate(), customer.getPhone(),
                new Money(customer.getMonthlyIncomeCents(), customer.getMonthlyIncomeCurrency()),
                new Address(address.getZipCode(), address.getStreet(), address.getNumber(), address.getComplement(),
                        address.getDistrict(), address.getCity(), address.getState()));
        return new Customer(customer.getId(), customer.getKeycloakSubject(), new Email(customer.getEmail()),
                new MaskedCpf(customer.getDocumentLastFive()), data, CustomerStatus.valueOf(customer.getStatus()),
                customer.getCreatedAt());
    }
}
