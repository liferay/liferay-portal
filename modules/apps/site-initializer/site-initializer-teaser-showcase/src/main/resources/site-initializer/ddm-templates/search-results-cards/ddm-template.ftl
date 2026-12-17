<style>
	.badge {
		font-size: .8rem;
		padding: 10px;
	}

	.card-title {
		font-size: 1rem;
	}

	.custom-checkbox label {
		padding-top:0.125rem;
	}

	.product-category {
		font-size: 0.8rem;
	}

	.suggested {
		background-color: #2e5aac !important;
		color: #ffffff !important;
	}
</style>

<#assign accountEntryId = renderRequest.getAttribute("COMMERCE_CONTEXT").getAccountEntry().getAccountEntryId() />

<div class="product-card-tiles">
	<#if entries?has_content>
		<#list entries as curCPCatalogEntry>
			<#assign
				productId = curCPCatalogEntry.getCProductId()

				cpDefinitionId = curCPCatalogEntry.getCPDefinitionId()
				productDetail = restClient.get("/headless-commerce-delivery-catalog/v1.0/channels/${chanelId}/products/${productId}?accountId=${accountEntryId}&nestedFields=categories,productSpecifications")

				categories = productDetail.categories
				featuredSpecificationKeys = ["fit", "weight", "material"]
				friendlyURL = cpContentHelper.getFriendlyURL(curCPCatalogEntry, themeDisplay)
				isSuggested = false
				productName = curCPCatalogEntry.getName()
				productSpecifications = productDetail.productSpecifications
				suggestedClass = ""
				tags = productDetail.tags
			/>

			<#if cpContentHelper.getDefaultCPSku(curCPCatalogEntry)?has_content>
				<#assign sku = cpContentHelper.getDefaultCPSku(curCPCatalogEntry).getSku() />
			<#else>
				<#assign sku = "" />
			</#if>

			<#if tags?seq_contains("suggested")>
				<#assign
					isSuggested = true
					suggestedClass = "suggested"
				/>
			</#if>

			<div class="cp-renderer">
				<div class="card d-flex flex-column product-card">
					<div class="card-item-first position-relative">
						<a href="${friendlyURL}">
							<img src="${defaultImageURL}" class="card-img-top" alt="${htmlUtil.escapeAttribute(productName)}" />
						</a>
					</div>

					<div class="card-body d-flex flex-column justify-content-between py-2 ${suggestedClass}">
						<div class="cp-information">
							<p class="card-title ${suggestedClass}" title="${htmlUtil.escapeAttribute(productName)}">
								<a class="${suggestedClass}" href="${friendlyURL}">
									<span class="text-truncate-inline">
										<span class="text-truncate">
											${htmlUtil.escape(productName)}
										</span>
									</span>
								</a>
							</p>

							<#if categories?has_content>
								<#assign categoryCount = 0 />

								<#list categories as category>
									<#if categoryCount gt 0>
										|
									</#if>

									<span class="product-category mb-1">${htmlUtil.escape(category.name)}</span>

									<#assign categoryCount++ />
								</#list>
							</#if>

							<#if productSpecifications?has_content>
								<#list productSpecifications as specification>
									<#if featuredSpecificationKeys?seq_contains(specification.specificationKey)>
										<span class="badge badge-secondary">${htmlUtil.escape(specification.value)}"</span>
									</#if>
								</#list>
							</#if>
						</div>
					</div>

					<div class="autofit-float autofit-row autofit-row-center compare-wishlist">
						<div class="autofit-col autofit-col-expand compare-checkbox">
							<div class="autofit-section">
								<div class="custom-checkbox custom-control custom-control-primary">
									<div class="custom-checkbox custom-control">
										<@liferay_commerce_ui["compare-checkbox"]
											CPCatalogEntry=curCPCatalogEntry
											label="Compare"
										/>
									</div>
								</div>
							</div>
						</div>
					</div>

					<div class="autofit-col">
						<div class="autofit-section">
							<@liferay_commerce_ui["add-to-wish-list"]
								CPCatalogEntry=curCPCatalogEntry
								large=false
							/>
						</div>
					</div>
				</div>
			</div>
		</#list>
	</#if>
</div>