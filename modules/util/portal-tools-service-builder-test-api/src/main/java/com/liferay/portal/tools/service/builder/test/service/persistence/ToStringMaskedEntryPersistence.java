/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.service.persistence;

import com.liferay.portal.kernel.service.persistence.BasePersistence;
import com.liferay.portal.tools.service.builder.test.exception.NoSuchToStringMaskedEntryException;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;

import org.osgi.annotation.versioning.ProviderType;

/**
 * The persistence interface for the to string masked entry service.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see ToStringMaskedEntryUtil
 * @generated
 */
@ProviderType
public interface ToStringMaskedEntryPersistence
	extends BasePersistence<ToStringMaskedEntry> {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify or reference this interface directly. Always use {@link ToStringMaskedEntryUtil} to access the to string masked entry persistence. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this interface.
	 */

	/**
	 * Creates a new to string masked entry with the primary key. Does not add the to string masked entry to the database.
	 *
	 * @param toStringMaskedEntryId the primary key for the new to string masked entry
	 * @return the new to string masked entry
	 */
	public ToStringMaskedEntry create(long toStringMaskedEntryId);

	/**
	 * Removes the to string masked entry with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry that was removed
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	public ToStringMaskedEntry remove(long toStringMaskedEntryId)
		throws NoSuchToStringMaskedEntryException;

	public ToStringMaskedEntry updateImpl(
		ToStringMaskedEntry toStringMaskedEntry);

	/**
	 * Returns the to string masked entry with the primary key or throws a <code>NoSuchToStringMaskedEntryException</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	public ToStringMaskedEntry findByPrimaryKey(long toStringMaskedEntryId)
		throws NoSuchToStringMaskedEntryException;

	/**
	 * Returns the to string masked entry with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry, or <code>null</code> if a to string masked entry with the primary key could not be found
	 */
	public ToStringMaskedEntry fetchByPrimaryKey(long toStringMaskedEntryId);

}
// LIFERAY-SERVICE-BUILDER-HASH:774758400