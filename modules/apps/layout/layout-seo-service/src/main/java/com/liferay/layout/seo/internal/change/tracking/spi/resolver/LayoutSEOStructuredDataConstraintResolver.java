/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.change.tracking.spi.resolver;

import com.liferay.change.tracking.spi.resolver.ConstraintResolver;
import com.liferay.change.tracking.spi.resolver.context.ConstraintResolverContext;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.ResourceBundleUtil;

import java.util.Locale;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;

/**
 * @author Mikel Lorza
 */
@Component(service = ConstraintResolver.class)
public class LayoutSEOStructuredDataConstraintResolver
	implements ConstraintResolver<LayoutSEOStructuredData> {

	@Override
	public String getConflictDescriptionKey() {
		return "duplicate-structured-data";
	}

	@Override
	public Class<LayoutSEOStructuredData> getModelClass() {
		return LayoutSEOStructuredData.class;
	}

	@Override
	public String getResolutionDescriptionKey() {
		return "duplicate-structured-data-was-removed";
	}

	@Override
	public ResourceBundle getResourceBundle(Locale locale) {
		return ResourceBundleUtil.getBundle(locale, getClass());
	}

	@Override
	public String[] getUniqueIndexColumnNames() {
		return new String[] {"companyId", "classNameId", "classPK"};
	}

	@Override
	public void resolveConflict(
			ConstraintResolverContext<LayoutSEOStructuredData>
				constraintResolverContext)
		throws PortalException {

		constraintResolverContext.mergeSourceCTModelIntoTargetCTModel();
	}

}