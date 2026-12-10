variable "control_plane_logging_config" {
	default={}
	type=object(
		{
			enabled=optional(bool, false)
		}
	)
}
variable "database_engine" {
	type=string
	validation {
		condition=contains(["mysql", "postgresql"], var.database_engine)
		error_message="The variable \"database_engine\" must be \"mysql\" or \"postgresql\"."
	}
}
variable "deployment_name" {
	type=string
	validation {
		condition=can(regex("^[a-z][a-z0-9-]{2,23}$", var.deployment_name))
		error_message="The variable \"deployment_name\" must be 3-24 characters, start with a lowercase letter, and contain only lowercase letters, numbers, and hyphens."
	}
}
variable "envoy_listener_ports" {
	default=["10080", "10443"]
	type=list(string)
}
variable "gke_security_group" {
	default=null
	type=string
}
variable "machine_type" {
	default="e2-standard-4"
	type=string
}
variable "master_authorized_networks" {
	default=["10.0.0.0/16",]
	type=list(string)
}
variable "master_ipv4_cidr_block" {
	default="172.16.0.0/28"
	type=string
}
variable "max_node_count" {
	default=8
	type=number
}
variable "min_master_version" {
	default="1.36.5-gke.2370002"
	type=string
	validation {
		condition=can(regex("^[0-9]+\\.[0-9]+\\.[0-9]+-gke\\.[0-9]+$", var.min_master_version))
		error_message="The variable \"min_master_version\" must be a full GKE version such as \"1.36.5-gke.2370002\"."
	}
}
variable "min_node_count" {
	default=1
	type=number
}
variable "project_id" {
	type=string
}
variable "region" {
	type=string
}
variable "spot_instances" {
	default=false
	type=bool
}
variable "vpc_cidr" {
	default="10.0.0.0/16"
	type=string
}