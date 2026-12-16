package dev.nexora.customers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

final class CustomerRequests {

    static final String CUSTOMERS = "/customers";
    static final String CURRENT_CUSTOMER = "/customers/me";

    private CustomerRequests() {
    }

    static JwtRequestPostProcessor tokenOf(UUID subject, String email) {
        return jwt().jwt(token -> token.subject(subject.toString()).claim("email", email));
    }

    static String uniqueEmail() {
        return "ana+" + UUID.randomUUID() + "@x.com";
    }

    static String validBody(String cpf) {
        return """
                {
                  "fullName": "Ana Souza",
                  "cpf": "%s",
                  "birthDate": "1990-05-20",
                  "phone": "+5511987654321",
                  "monthlyIncome": { "amountCents": 500000, "currency": "BRL" },
                  "address": {
                    "zipCode": "01310100", "street": "Av. Paulista", "number": "1000",
                    "complement": "apto 12", "district": "Bela Vista", "city": "São Paulo", "state": "SP"
                  }
                }
                """.formatted(cpf);
    }

    static MvcTestResult register(MockMvcTester mvc, JwtRequestPostProcessor token, String body) {
        return mvc.post().uri(CUSTOMERS).with(token).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }
}
