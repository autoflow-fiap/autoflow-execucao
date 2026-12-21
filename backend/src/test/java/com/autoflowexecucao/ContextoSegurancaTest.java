package com.autoflowexecucao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-secret-test-secret-test-secret-123456",
        "aws.region=us-east-1",
        "app.dynamodb.endpoint=http://localhost:1"
})
@AutoConfigureMockMvc
class ContextoSegurancaTest {
    @Autowired
    MockMvc mvc;

    @Test
    void contextoSobeERotasExigemAutenticacao() throws Exception {
        mvc.perform(get("/servicos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/execucao/ordens-servico/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
