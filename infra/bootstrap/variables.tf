variable "location" {
  description = "Azure region. Student subscriptions allow only some."
  type        = string
  default     = "spaincentral"
}

variable "name" {
  description = "Prefix of the resource names."
  type        = string
  default     = "padel-league"
}

variable "storage_account_name" {
  description = "Globally unique name of the account that holds the Terraform state."
  type        = string

  validation {
    condition     = can(regex("^[a-z0-9]{3,24}$", var.storage_account_name))
    error_message = "Use 3 to 24 lowercase letters and digits."
  }
}

variable "github_oidc_subject" {
  description = "Exact subject of the tokens GitHub issues for the production environment of this repository."
  type        = string

  validation {
    # Repositories created after 2026-07-15 have @<id> after the owner and the repository.
    condition     = can(regex("^repo:[^/:*]+/[^/:*]+:environment:production$", var.github_oidc_subject))
    error_message = "Use repo:OWNER@OWNER_ID/REPO@REPO_ID:environment:production, or the form without ids for older repositories."
  }
}

variable "monthly_budget" {
  description = "In the billing currency of the subscription."
  type        = number
  default     = 15
}

variable "budget_start_date" {
  description = "First day of a month, not before the current one when created."
  type        = string
  default     = "2026-12-01T00:00:00Z"
}
