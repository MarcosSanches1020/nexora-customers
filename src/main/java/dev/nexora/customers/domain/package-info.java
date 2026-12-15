/**
 * Dominio do customers: entidades, regras e as PORTAS (interfaces) que o dominio
 * expoe ou de que precisa.
 *
 * <p>Regra do hexagonal (ARQUITETURA.md, secao 3): a seta sempre aponta pra dentro.
 * Nada aqui importa Spring, JPA, Kafka ou qualquer classe de
 * {@code dev.nexora.customers.infrastructure}. E o que permite testar a regra sem
 * Spring, sem banco e sem Docker.
 */
package dev.nexora.customers.domain;
