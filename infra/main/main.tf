terraform {
  # Settings come from backend.hcl, which is not committed.
  backend "azurerm" {}
}

provider "azurerm" {
  features {}

  # The subscription comes from ARM_SUBSCRIPTION_ID.
  resource_provider_registrations = "none"
}

data "azurerm_resource_group" "app" {
  name = var.resource_group_name
}

resource "azurerm_kubernetes_cluster" "this" {
  name                = var.name
  resource_group_name = data.azurerm_resource_group.app.name
  location            = var.location
  dns_prefix          = var.name
  kubernetes_version  = var.kubernetes_version
  sku_tier            = "Free"

  # Reached only with `az aks command invoke`.
  private_cluster_enabled = true
  run_command_enabled     = true

  # An upgrade would need an extra node, above the student quota. Recreate the cluster instead.
  node_os_upgrade_channel = "None"

  default_node_pool {
    name            = "system"
    vm_size         = var.node_size
    node_count      = var.node_count
    os_disk_size_gb = 32

    # The values AKS sets by itself.
    upgrade_settings {
      max_surge = "10%"
    }
  }

  # Fixed number of nodes.
  node_provisioning_profile {
    mode = "Manual"
  }

  identity {
    type = "SystemAssigned"
  }

  # The network is managed by AKS: an own one would need role assignments.
  network_profile {
    network_plugin      = "azure"
    network_plugin_mode = "overlay"
    network_data_plane  = "cilium"
    network_policy      = "cilium"
    load_balancer_sku   = "standard"
    outbound_type       = "loadBalancer"
  }
}
