package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.output.security.CurrentUser;

import java.util.Optional;

public interface CurrentUserGateway {

    Optional<CurrentUser> getCurrentUser();
}
