package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.cliente.ClienteStatus;
import com.autoflowexecucao.domain.usuario.Usuario;

public interface UserAuthGateway {

    void save(Usuario usuario);

    void save(Usuario usuario, ClienteStatus clienteStatus);

    void save(Usuario usuario, ClienteStatus clienteStatus, String previousCpfCnpj);

    void delete(Usuario usuario);
}
