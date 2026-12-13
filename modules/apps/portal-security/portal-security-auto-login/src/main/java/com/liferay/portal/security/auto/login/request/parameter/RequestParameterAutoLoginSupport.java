/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auto.login.request.parameter;

import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.security.auth.Authenticator;
import com.liferay.portal.kernel.security.auto.login.AutoLogin;
import com.liferay.portal.kernel.security.auto.login.BaseAutoLogin;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Shuyang Zhou
 */
@Component(
	property = {"private.auto.login=true", "type=request.parameter"},
	service = AutoLogin.class
)
public class RequestParameterAutoLoginSupport extends BaseAutoLogin {

	@Override
	protected String[] doLogin(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		String login = ParamUtil.getString(httpServletRequest, getLoginParam());

		if (Validator.isNull(login)) {
			return null;
		}

		String password = ParamUtil.getString(
			httpServletRequest, getPasswordParam());

		if (Validator.isNull(password)) {
			return null;
		}

		int authResult = Authenticator.FAILURE;

		Company company = _portal.getCompany(httpServletRequest);

		String authType = company.getAuthType();

		Map<String, Object> resultsMap = new HashMap<>();

		if (authType.equals(CompanyConstants.AUTH_TYPE_EA)) {
			authResult = _userLocalService.authenticateByEmailAddress(
				company.getCompanyId(), login, password, Collections.emptyMap(),
				Collections.emptyMap(), resultsMap);
		}
		else if (authType.equals(CompanyConstants.AUTH_TYPE_SN)) {
			authResult = _userLocalService.authenticateByScreenName(
				company.getCompanyId(), login, password, Collections.emptyMap(),
				Collections.emptyMap(), resultsMap);
		}
		else if (authType.equals(CompanyConstants.AUTH_TYPE_ID)) {
			authResult = _userLocalService.authenticateByUserId(
				company.getCompanyId(), GetterUtil.getLong(login), password,
				Collections.emptyMap(), Collections.emptyMap(), resultsMap);
		}

		if (authResult != Authenticator.SUCCESS) {
			return null;
		}

		return new String[] {
			String.valueOf(MapUtil.getLong(resultsMap, "userId")), password,
			Boolean.FALSE.toString()
		};
	}

	protected String getLoginParam() {
		return _LOGIN_PARAM;
	}

	protected String getPasswordParam() {
		return _PASSWORD_PARAM;
	}

	private static final String _LOGIN_PARAM = "parameterAutoLoginLogin";

	private static final String _PASSWORD_PARAM = "parameterAutoLoginPassword";

	@Reference
	private Portal _portal;

	@Reference
	private UserLocalService _userLocalService;

}