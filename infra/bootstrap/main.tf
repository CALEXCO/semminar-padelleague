# Run once by a human. The state stays local and is ignored by git.
provider "azurerm" {
  features {}

  # The subscription comes from ARM_SUBSCRIPTION_ID.
  resource_provider_registrations = "none"
  storage_use_azuread             = true
}

data "azurerm_client_config" "current" {}

resource "azurerm_resource_provider_registration" "this" {
  for_each = toset([
    "Microsoft.Compute",
    "Microsoft.ContainerService",
    "Microsoft.ManagedIdentity",
    "Microsoft.Network",
    "Microsoft.Storage",
  ])

  name = each.value
}

# Application. Outside the main configuration, so that the pipeline needs no role on the subscription.
resource "azurerm_resource_group" "app" {
  name     = var.name
  location = var.location
}

# Terraform state and pipeline identity. The pipeline cannot manage this group.
resource "azurerm_resource_group" "bootstrap" {
  name     = "${var.name}-bootstrap"
  location = var.location
}

resource "azurerm_storage_account" "state" {
  name                = var.storage_account_name
  resource_group_name = azurerm_resource_group.bootstrap.name
  location            = azurerm_resource_group.bootstrap.location

  account_tier             = "Standard"
  account_replication_type = "LRS"

  min_tls_version                  = "TLS1_2"
  https_traffic_only_enabled       = true
  shared_access_key_enabled        = false
  default_to_oauth_authentication  = true
  allow_nested_items_to_be_public  = false
  cross_tenant_replication_enabled = false
  local_user_enabled               = false

  blob_properties {
    versioning_enabled = true

    delete_retention_policy {
      days = 7
    }

    container_delete_retention_policy {
      days = 7
    }
  }

  depends_on = [azurerm_resource_provider_registration.this]
}

resource "azurerm_storage_container" "state" {
  name                  = "tfstate"
  storage_account_id    = azurerm_storage_account.state.id
  container_access_type = "private"
}

resource "azurerm_user_assigned_identity" "pipeline" {
  name                = "${var.name}-pipeline"
  resource_group_name = azurerm_resource_group.bootstrap.name
  location            = azurerm_resource_group.bootstrap.location

  depends_on = [azurerm_resource_provider_registration.this]
}

resource "azurerm_federated_identity_credential" "github" {
  name                      = "github-production"
  user_assigned_identity_id = azurerm_user_assigned_identity.pipeline.id
  issuer                    = "https://token.actions.githubusercontent.com"
  audience                  = ["api://AzureADTokenExchange"]
  subject                   = var.github_oidc_subject
}

resource "azurerm_role_assignment" "pipeline_app" {
  scope                = azurerm_resource_group.app.id
  role_definition_name = "Contributor"
  principal_id         = azurerm_user_assigned_identity.pipeline.principal_id
  principal_type       = "ServicePrincipal"
}

resource "azurerm_role_assignment" "pipeline_state" {
  scope                = azurerm_storage_container.state.id
  role_definition_name = "Storage Blob Data Contributor"
  principal_id         = azurerm_user_assigned_identity.pipeline.principal_id
  principal_type       = "ServicePrincipal"
}

# Owner does not include access to blob data.
resource "azurerm_role_assignment" "operator_state" {
  scope                = azurerm_storage_container.state.id
  role_definition_name = "Storage Blob Data Contributor"
  principal_id         = data.azurerm_client_config.current.object_id
}

# On the subscription, because AKS creates its nodes in another resource group. Notifies; it does not stop spending.
resource "azurerm_consumption_budget_subscription" "this" {
  name            = var.name
  subscription_id = "/subscriptions/${data.azurerm_client_config.current.subscription_id}"
  amount          = var.monthly_budget
  time_grain      = "Monthly"

  time_period {
    start_date = var.budget_start_date
  }

  dynamic "notification" {
    for_each = { 50 = "Actual", 80 = "Actual", 100 = "Forecasted" }

    content {
      enabled        = true
      operator       = "GreaterThanOrEqualTo"
      threshold      = tonumber(notification.key)
      threshold_type = notification.value
      contact_roles  = ["Owner"]
    }
  }
}
