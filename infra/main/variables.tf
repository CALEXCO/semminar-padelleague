variable "resource_group_name" {
  description = "Existing group created by infra/bootstrap."
  type        = string
  default     = "padel-league"
}

variable "name" {
  description = "Name of the cluster."
  type        = string
  default     = "padel-league"
}

variable "location" {
  description = "Azure region. Student subscriptions allow only some."
  type        = string
  default     = "spaincentral"
}

variable "kubernetes_version" {
  description = "Minor version; AKS picks the patch."
  type        = string
  default     = "1.36"
}

variable "node_size" {
  description = "x64 size. System nodes may not use B-series."
  type        = string
  default     = "Standard_D2s_v4"
}

variable "node_count" {
  type    = number
  default = 2

  validation {
    condition     = contains([1, 2, 3], var.node_count)
    error_message = "Use one to three nodes."
  }
}
