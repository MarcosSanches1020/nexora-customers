/**
 * Infraestrutura do customers: os ADAPTERS que implementam ou acionam as portas do
 * dominio (REST controller, consumidor Kafka, repositorio JPA, publisher da outbox...).
 *
 * <p>Este pacote conhece o dominio; o dominio nao conhece este pacote
 * (ARQUITETURA.md, secao 3).
 */
package dev.nexora.customers.infrastructure;
