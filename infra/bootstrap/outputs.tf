output "resource_group_name" {
  value = azurerm_resource_group.app.name
}

output "state_container_name" {
  value = azurerm_storage_container.state.name
}

output "pipeline_client_id" {
  description = "AZURE_CLIENT_ID secret of the GitHub environment."
  value       = azurerm_user_assigned_identity.pipeline.client_id
  sensitive   = true
}
