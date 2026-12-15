package dev.nexora.customers.infrastructure.web.mapper;

import org.springframework.stereotype.Component;

import dev.nexora.customers.application.service.RegisterCustomerCommand;
import dev.nexora.customers.domain.model.Address;
import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.Money;
import dev.nexora.customers.domain.model.PersonalData;
import dev.nexora.customers.infrastructure.web.dto.request.AddressRequest;
import dev.nexora.customers.infrastructure.web.dto.request.RegisterCustomerRequest;
import dev.nexora.customers.infrastructure.web.dto.response.AddressResponse;
import dev.nexora.customers.infrastructure.web.dto.response.CustomerResponse;
import dev.nexora.customers.infrastructure.web.dto.response.MoneyResponse;
import dev.nexora.customers.infrastructure.web.security.AuthenticatedUser;

@Component
public class CustomerWebMapper {

    public RegisterCustomerCommand toCommand(AuthenticatedUser user, RegisterCustomerRequest request) {
        PersonalData personalData = new PersonalData(request.fullName(), request.birthDate(), request.phone(),
                new Money(request.monthlyIncome().amountCents(), request.monthlyIncome().currency()),
                toAddress(request.address()));
        return new RegisterCustomerCommand(user.subject(), user.email(), new Cpf(request.cpf()), personalData);
    }

    public CustomerResponse toResponse(Customer customer) {
        PersonalData data = customer.personalData();
        Address address = data.residentialAddress();
        return new CustomerResponse(customer.id(), data.fullName(), customer.email().value(),
                customer.cpf().value(), data.birthDate(), data.phone(),
                new MoneyResponse(data.monthlyIncome().amountCents(), data.monthlyIncome().currency()),
                new AddressResponse(address.zipCode(), address.street(), address.number(), address.complement(),
                        address.district(), address.city(), address.state()),
                customer.status().name(), customer.createdAt());
    }

    private static Address toAddress(AddressRequest address) {
        return new Address(address.zipCode(), address.street(), address.number(), blankAsAbsent(address.complement()),
                address.district(), address.city(), address.state());
    }

    private static String blankAsAbsent(String optional) {
        return optional == null || optional.isBlank() ? null : optional;
    }
}
