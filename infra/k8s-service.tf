resource "kubectl_manifest" "execucao_service" {
  yaml_body = file("${path.module}/../k8s/execucao-service-internal.yaml")
}

resource "kubectl_manifest" "execucao_service_gateway" {
  yaml_body = file("${path.module}/../k8s/execucao-service-gateway.yaml")
}


