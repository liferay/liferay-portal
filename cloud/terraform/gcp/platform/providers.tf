provider "google" {
	default_labels={
		deployment_name=var.deployment_name
	}
	project=var.project_id
	region=var.region
}
terraform {
	backend "gcs" {}
	required_providers {
		google={
			source="hashicorp/google"
			version="~> 8.1"
		}
		random={
			source="hashicorp/random"
			version="~> 3.8.1"
		}
	}
	required_version=">=1.5.0"
}