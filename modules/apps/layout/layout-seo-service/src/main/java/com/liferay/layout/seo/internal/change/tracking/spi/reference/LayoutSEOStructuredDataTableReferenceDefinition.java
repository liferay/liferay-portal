/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.change.tracking.spi.reference;

import com.liferay.change.tracking.spi.reference.TableReferenceDefinition;
import com.liferay.change.tracking.spi.reference.builder.ChildTableReferenceInfoBuilder;
import com.liferay.change.tracking.spi.reference.builder.ParentTableReferenceInfoBuilder;
import com.liferay.layout.seo.model.LayoutSEOStructuredDataTable;
import com.liferay.layout.seo.service.persistence.LayoutSEOStructuredDataPersistence;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTable;
import com.liferay.portal.kernel.service.persistence.BasePersistence;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(service = TableReferenceDefinition.class)
public class LayoutSEOStructuredDataTableReferenceDefinition
	implements TableReferenceDefinition<LayoutSEOStructuredDataTable> {

	@Override
	public void defineChildTableReferences(
		ChildTableReferenceInfoBuilder<LayoutSEOStructuredDataTable>
			childTableReferenceInfoBuilder) {
	}

	@Override
	public void defineParentTableReferences(
		ParentTableReferenceInfoBuilder<LayoutSEOStructuredDataTable>
			parentTableReferenceInfoBuilder) {

		parentTableReferenceInfoBuilder.groupedModel(
			LayoutSEOStructuredDataTable.INSTANCE
		).classNameReference(
			LayoutSEOStructuredDataTable.INSTANCE.classPK,
			LayoutTable.INSTANCE.plid, Layout.class
		);
	}

	@Override
	public BasePersistence<?> getBasePersistence() {
		return _layoutSEOStructuredDataPersistence;
	}

	@Override
	public LayoutSEOStructuredDataTable getTable() {
		return LayoutSEOStructuredDataTable.INSTANCE;
	}

	@Reference
	private LayoutSEOStructuredDataPersistence
		_layoutSEOStructuredDataPersistence;

}