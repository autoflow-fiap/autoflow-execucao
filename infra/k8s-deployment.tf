resource "kubectl_manifest" "execucao_deployment" {
  yaml_body = templatefile("${path.module}/../k8s/execucao-deployment.yaml", {
    dockerhub_username      = var.dockerhub_username
    image_tag               = var.execucao_image_tag
    application_config_hash = sha256(jsonencode(local.application_config))
    newrelic_apm_required   = var.enable_newrelic_apm
  })
  ignore_fields = ["spec.replicas"]
  depends_on    = [kubectl_manifest.execucao_config]
}

resource "kubectl_manifest" "execucao_hpa" {
  yaml_body  = file("${path.module}/../k8s/hpa.yaml")
  depends_on = [kubectl_manifest.execucao_deployment]
}
