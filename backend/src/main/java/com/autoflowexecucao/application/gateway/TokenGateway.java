package com.autoflowexecucao.application.gateway;

public interface TokenGateway {

    String generateToken(String subject, String role);
}
