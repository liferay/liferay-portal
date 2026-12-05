/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.users.admin.test.util.search;

import com.liferay.portal.kernel.service.ServiceContext;

import java.util.Locale;

/**
 * @author André de Oliveira
 */
public class UserBlueprint {

	public int getBirthdayDay() {
		return _birthdayDay;
	}

	public int getBirthdayMonth() {
		return _birthdayMonth;
	}

	public int getBirthdayYear() {
		return _birthdayYear;
	}

	public long getCompanyId() {
		return _companyId;
	}

	public String getEmailAddress() {
		return _emailAddress;
	}

	public String getFirstName() {
		return _firstName;
	}

	public long[] getGroupIds() {
		return _groupIds;
	}

	public String getJobTitle() {
		return _jobTitle;
	}

	public String getLastName() {
		return _lastName;
	}

	public Locale getLocale() {
		return _locale;
	}

	public String getMiddleName() {
		return _middleName;
	}

	public String getPassword1() {
		return _password1;
	}

	public String getPassword2() {
		return _password2;
	}

	public String getScreenName() {
		return _screenName;
	}

	public ServiceContext getServiceContext() {
		return _serviceContext;
	}

	public boolean isAutoPassword() {
		return _autoPassword;
	}

	public static class Builder {

		public Builder(
			int birthdayDay, int birthdayMonth, int birthdayYear,
			long companyId, String emailAddress, String firstName,
			String lastName, String screenName) {

			_birthdayDay = birthdayDay;
			_birthdayMonth = birthdayMonth;
			_birthdayYear = birthdayYear;
			_companyId = companyId;
			_emailAddress = emailAddress;
			_firstName = firstName;
			_lastName = lastName;
			_screenName = screenName;
		}

		public Builder autoPassword(boolean autoPassword) {
			_autoPassword = autoPassword;

			return this;
		}

		public UserBlueprint build() {
			return new UserBlueprint(this);
		}

		public Builder groupIds(long... groupIds) {
			_groupIds = groupIds;

			return this;
		}

		public Builder jobTitle(String jobTitle) {
			_jobTitle = jobTitle;

			return this;
		}

		public Builder locale(Locale locale) {
			_locale = locale;

			return this;
		}

		public Builder middleName(String middleName) {
			_middleName = middleName;

			return this;
		}

		public Builder password1(String password1) {
			_password1 = password1;

			return this;
		}

		public Builder password2(String password2) {
			_password2 = password2;

			return this;
		}

		public Builder serviceContext(ServiceContext serviceContext) {
			_serviceContext = serviceContext;

			return this;
		}

		private boolean _autoPassword;
		private final int _birthdayDay;
		private final int _birthdayMonth;
		private final int _birthdayYear;
		private final long _companyId;
		private final String _emailAddress;
		private final String _firstName;
		private long[] _groupIds;
		private String _jobTitle;
		private final String _lastName;
		private Locale _locale;
		private String _middleName;
		private String _password1;
		private String _password2;
		private final String _screenName;
		private ServiceContext _serviceContext;

	}

	private UserBlueprint(Builder builder) {
		_autoPassword = builder._autoPassword;
		_birthdayDay = builder._birthdayDay;
		_birthdayMonth = builder._birthdayMonth;
		_birthdayYear = builder._birthdayYear;
		_companyId = builder._companyId;
		_emailAddress = builder._emailAddress;
		_firstName = builder._firstName;
		_groupIds = builder._groupIds;
		_jobTitle = builder._jobTitle;
		_lastName = builder._lastName;
		_locale = builder._locale;
		_middleName = builder._middleName;
		_password1 = builder._password1;
		_password2 = builder._password2;
		_screenName = builder._screenName;
		_serviceContext = builder._serviceContext;
	}

	private final boolean _autoPassword;
	private final int _birthdayDay;
	private final int _birthdayMonth;
	private final int _birthdayYear;
	private final long _companyId;
	private final String _emailAddress;
	private final String _firstName;
	private final long[] _groupIds;
	private final String _jobTitle;
	private final String _lastName;
	private final Locale _locale;
	private final String _middleName;
	private final String _password1;
	private final String _password2;
	private final String _screenName;
	private final ServiceContext _serviceContext;

}