/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.significance;

import com.liferay.portal.search.script.Script;

/**
 * @author Michael C. Han
 * @author André de Oliveira
 */
public class ScriptSignificanceHeuristic implements SignificanceHeuristic {

	public ScriptSignificanceHeuristic(Script script) {
		_script = script;
	}

	public Script getScript() {
		return _script;
	}

	private final Script _script;

}