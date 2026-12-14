resource "azurerm_policy_definition" "deletion_protection" {
	description="Denies deleting resources tagged deletion-protection=true. Set database.deletionProtection to false on the LiferayInfrastructure to delete its database server."
	display_name="${var.deployment_name} deletion protection"
	mode="Indexed"
	name="${var.deployment_name}-deletion-protection"
	policy_rule=jsonencode({
		if={
			equals="true"
			field="tags['deletion-protection']"
		}
		then={
			details={
				actionNames=["delete"]
			}
			effect="denyAction"
		}
	})
	policy_type="Custom"
}
resource "azurerm_resource_group_policy_assignment" "deletion_protection" {
	name="${var.deployment_name}-deletion-protection"
	policy_definition_id=azurerm_policy_definition.deletion_protection.id
	resource_group_id=data.azurerm_resource_group.liferay.id
}