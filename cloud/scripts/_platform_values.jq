def bootstrap_values($configuration; $infrastructure_provider_chart_name; $liferay_chart_name):
	.platformBaseConfig.platformComponents.values.networkPolicy.apiServerSources as $api_server_sources
	| ($configuration.argocd // {}) as $argocd
	| $configuration.artifacts as $artifacts
	| "\($configuration.deployment_name)-secret-store" as $cluster_secret_store_name
	| $configuration.gitops.repository as $repository
	| $argocd.gateway as $gateway
	| def field($type; $name; $key):
		$artifacts[$type][$name][$key] // error("artifacts.\($type).\($name).\($key) is missing");
	def chart($name):
		{
			repoURL: "oci://\(field("charts"; $name; "registry"))/\($name)",
			targetRevision: field("charts"; $name; "version")
		};
	def image($name):
		{
			repository: "\(field("images"; $name; "registry"))/\($name)",
			tag: field("images"; $name; "version")
		};
	{
		platformBaseConfig: (
			(.platformBaseConfig // {})
			* {
				argocd: {
					sso: {
						credentialsSecretKey: ($gateway.sso_credentials_secret_key // "")
					}
				},
				clusterSecretStore: {
					name: $cluster_secret_store_name
				},
				gitops: {
					repository: (
						{
							credentialsSecretName: $repository.credentials_secret_name,
							method: $repository.method,
							revision: $repository.revision,
							url: $repository.url
						}
						| with_entries(select(.value != null)))
				},
				platformComponents: (
					chart("liferay-platform-components")
					+ {
						values: (
							{
								argocd: (
									if $gateway == null then
										{}
									else
										{
											gateway: (
												{
													enabled: true,
													hostname: $gateway.hostname
												}
												+ (
													if $gateway.tls_external_secret_key == null then
														{}
													else
														{
															tls: {
																externalSecretKey: $gateway.tls_external_secret_key
															}
														}
													end))
										}
									end),
								clusterSecretStoreName: $cluster_secret_store_name,
								dxpOperator: (
									chart("liferay-dxp-operator")
									+ {
										values: {
											image: image("liferay-dxp-operator")
										}
									}),
								gitops: {
									repository: (
										{
											revision: $repository.revision,
											url: $repository.url
										}
										| with_entries(select(.value != null)))
								},
								infrastructure: chart("liferay-infrastructure"),
								infrastructureProvider: chart($infrastructure_provider_chart_name),
								liferay: chart($liferay_chart_name),
								observability: chart("observability")
							}
							| with_entries(select(.value != {})))
					})
			}),
		platformBaseOperators: (
			(.platformBaseOperators // {})
			* {
				argocd: (
					{
						adminLoginEnabled: (if $argocd.admin_login_enabled == null then ($gateway.sso_credentials_secret_key // "") == "" else $argocd.admin_login_enabled end),
						sso: {
							enabled: (($gateway.sso_credentials_secret_key // "") != "")
						}
					}
					+ (
						if $gateway == null then
							{}
						else
							{
								url: "\(if $gateway.tls_external_secret_key == null then "http" else "https" end)://\($gateway.hostname)"
							}
						end)),
				networkPolicy: {
					apiServerSources: $api_server_sources
				}
			}),
		platformNodePools: (.platformNodePools // {})
	};