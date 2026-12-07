/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.servlet.taglib.aui;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.content.security.policy.ContentSecurityPolicyNonceProviderUtil;
import com.liferay.portal.kernel.util.IntegerWrapper;
import com.liferay.portal.kernel.util.Mergeable;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.IOException;
import java.io.Serializable;
import java.io.Writer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

/**
 * @author Brian Wing Shun Chan
 * @author Shuyang Zhou
 */
public class ScriptData implements Mergeable<ScriptData>, Serializable {

	public void append(String portletId, JSFragment jsFragment) {
		if (Validator.isNull(portletId)) {
			portletId = StringPool.BLANK;
		}

		PortletData portletData = _portletDataMap.get(portletId);

		if (portletData == null) {
			portletData = new PortletData();

			PortletData oldPortletData = _portletDataMap.putIfAbsent(
				portletId, portletData);

			if (oldPortletData != null) {
				portletData = oldPortletData;
			}
		}

		portletData.add(jsFragment);
	}

	public void append(
		String portletId, String content, String modules,
		ModulesType modulesType) {

		if (Validator.isNull(modules)) {
			append(portletId, new JSFragment(content));
		}
		else {
			if (modulesType == ModulesType.AUI) {
				List<String> auiModules = new ArrayList<>();

				for (String module : StringUtil.split(modules)) {
					auiModules.add(StringUtil.trim(module));
				}

				append(
					portletId, new JSFragment(null, auiModules, content, null));
			}
			else {
				append(
					portletId,
					new JSFragment(
						_parseAMDRequires(modules), null, content, null));
			}
		}
	}

	public void append(
		String portletId, StringBundler contentSB, String modules,
		ModulesType modulesType) {

		append(portletId, contentSB.toString(), modules, modulesType);
	}

	public void mark() {
		for (PortletData portletData : _portletDataMap.values()) {
			portletData.mark();
		}
	}

	@Override
	public ScriptData merge(ScriptData scriptData) {
		if ((scriptData != null) && (scriptData != this)) {
			_portletDataMap.putAll(scriptData._portletDataMap);
		}

		return this;
	}

	public void reset() {
		for (PortletData portletData : _portletDataMap.values()) {
			portletData.reset();
		}
	}

	@Override
	public ScriptData split() {
		return new ScriptData();
	}

	public void writeTo(Writer writer) throws IOException {
		_write(_portletDataMap.values(), writer);
	}

	public void writeTo(Writer writer, String portletId) throws IOException {
		PortletData portletData = _portletDataMap.remove(portletId);

		if (portletData == null) {
			return;
		}

		_write(Collections.singleton(portletData), writer);
	}

	public static enum ModulesType {

		AUI, ES6

	}

	protected ConcurrentMap<String, PortletData> getPortletDataMap() {
		return _portletDataMap;
	}

	private Map<AMDRequire, AMDRequire> _computeAMDRequiresMap(
		Collection<PortletData> portletDatas,
		Map<String, IntegerWrapper> usedAliases) {

		Map<AMDRequire, AMDRequire> amdRequiresMap = new HashMap<>();

		for (PortletData portletData : portletDatas) {
			for (JSFragment jsFragment : portletData.getJSFragments()) {
				for (AMDRequire amdRequire : jsFragment.getAMDRequires()) {
					if (amdRequiresMap.containsKey(amdRequire)) {
						continue;
					}

					String alias = amdRequire.getAlias();

					IntegerWrapper integerWrapper = usedAliases.get(alias);

					if (integerWrapper != null) {
						alias += integerWrapper.getValue();

						integerWrapper.increment();
					}
					else {
						usedAliases.put(alias, new IntegerWrapper(1));
					}

					amdRequiresMap.put(
						amdRequire,
						new AMDRequire(alias, amdRequire.getModule()));
				}
			}
		}

		return amdRequiresMap;
	}

	private Set<String> _computeAUIUseSet(
		Collection<PortletData> portletDatas) {

		Set<String> auiUses = new HashSet<>();

		for (PortletData portletData : portletDatas) {
			for (JSFragment jsFragment : portletData.getJSFragments()) {
				auiUses.addAll(jsFragment.getAUIUses());
			}
		}

		return auiUses;
	}

	private Map<ESImport, ESImport> _computeESImportsMap(
		Collection<PortletData> portletDatas,
		Map<String, IntegerWrapper> usedAliases) {

		Map<ESImport, ESImport> esImportsMap = new HashMap<>();

		for (PortletData portletData : portletDatas) {
			for (JSFragment jsFragment : portletData.getJSFragments()) {
				for (ESImport esImport : jsFragment.getESImports()) {
					if (esImportsMap.containsKey(esImport)) {
						continue;
					}

					String alias = esImport.getAlias();

					if (!Validator.isBlank(alias)) {
						IntegerWrapper integerWrapper = usedAliases.get(alias);

						if (integerWrapper != null) {
							alias += integerWrapper.getValue();

							integerWrapper.increment();
						}
						else {
							usedAliases.put(alias, new IntegerWrapper(0));
						}
					}

					esImportsMap.put(
						esImport,
						new ESImport(
							alias, esImport.getModule(), esImport.getSymbol()));
				}
			}
		}

		return esImportsMap;
	}

	private StringBundler _computeRawCode(
		Collection<PortletData> portletDatas) {

		StringBundler sb = new StringBundler();

		for (PortletData portletData : portletDatas) {
			for (JSFragment jsFragment : portletData.getJSFragments()) {
				String code = jsFragment.getCode();

				if (Validator.isNull(code) || !jsFragment.isRaw()) {
					continue;
				}

				sb.append(code);
				sb.append("\n");
			}
		}

		return sb;
	}

	private String[] _getNameAndAlias(String requirePart) {
		requirePart = requirePart.trim();

		String[] parts = _whitespacePattern.split(requirePart, 4);

		if ((parts.length == 3) &&
			StringUtil.equalsIgnoreCase(parts[1], "as")) {

			return new String[] {parts[0], parts[2]};
		}

		return new String[] {requirePart, null};
	}

	private Collection<AMDRequire> _parseAMDRequires(String require) {
		List<AMDRequire> amdRequires = new ArrayList<>();

		String[] requireParts = require.split(StringPool.COMMA);

		for (String requirePart : requireParts) {
			String[] nameAndAlias = _getNameAndAlias(requirePart);

			AMDRequire amdRequire = null;

			if (nameAndAlias[1] == null) {
				amdRequire = new AMDRequire(nameAndAlias[0]);
			}
			else {
				amdRequire = new AMDRequire(nameAndAlias[1], nameAndAlias[0]);
			}

			amdRequires.add(amdRequire);
		}

		return amdRequires;
	}

	private void _write(Collection<PortletData> portletDatas, Writer writer)
		throws IOException {

		StringBundler rawCodeSB = _computeRawCode(portletDatas);

		if (rawCodeSB.index() > 0) {
			writer.write("<script");
			writer.write(
				ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(null));
			writer.write(" type=\"text/javascript\">\n");

			rawCodeSB.writeTo(writer);

			writer.write("\n</script>");
		}

		Map<String, IntegerWrapper> usedAliases = new HashMap<>();

		Map<ESImport, ESImport> esImportsMap = _computeESImportsMap(
			portletDatas, usedAliases);

		writer.write("<script");
		writer.write(
			ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(null));

		if (esImportsMap.isEmpty()) {
			writer.write(">\n");
		}
		else {
			writer.write(" type=\"module\">\n");
		}

		for (ESImport esImport : esImportsMap.values()) {
			writer.write("import ");

			String symbol = esImport.getSymbol();
			String alias = esImport.getAlias();

			if (!Validator.isBlank(symbol)) {
				writer.write(StringPool.OPEN_CURLY_BRACE);
				writer.write(symbol);

				if (!Validator.isBlank(alias) &&
					!Objects.equals(alias, symbol)) {

					writer.write(" as ");
					writer.write(alias);
				}

				writer.write("} from ");
			}
			else if (!Validator.isBlank(alias)) {
				writer.write(alias);
				writer.write(" from ");
			}

			writer.write(StringPool.APOSTROPHE);
			writer.write(esImport.getModule());
			writer.write("';\n");
		}

		Map<AMDRequire, AMDRequire> amdRequiresMap = _computeAMDRequiresMap(
			portletDatas, usedAliases);

		if (!amdRequiresMap.isEmpty()) {
			writer.write("Liferay.Loader.require(\n");

			for (AMDRequire amdRequire : amdRequiresMap.values()) {
				writer.write(StringPool.APOSTROPHE);
				writer.write(amdRequire.getModule());
				writer.write("',\n");
			}

			writer.write("function(");

			String delimiter = StringPool.BLANK;

			for (AMDRequire amdRequire : amdRequiresMap.values()) {
				writer.write(delimiter);
				writer.write(amdRequire.getAlias());

				delimiter = StringPool.COMMA_AND_SPACE;
			}

			writer.write(") {\ntry {\n");
		}

		Set<String> auiUses = _computeAUIUseSet(portletDatas);

		if (!auiUses.isEmpty()) {
			writer.write("AUI().use(\n");

			for (String auiUse : auiUses) {
				writer.write("  '");
				writer.write(auiUse);
				writer.write("',\n");
			}

			writer.write("function(A) {\n");
		}

		_writeNonrawCode(amdRequiresMap, esImportsMap, portletDatas, writer);

		if (!auiUses.isEmpty()) {
			writer.write("});\n");
		}

		if (!amdRequiresMap.isEmpty()) {
			writer.write("} catch (err) {\n\tconsole.error(err);\n}\n});\n");
		}

		writer.write("\n</script>");
	}

	private void _writeAliasConstant(
			String alias, String requestedAlias, Writer writer)
		throws IOException {

		if (Objects.equals(alias, requestedAlias)) {
			return;
		}

		writer.write("const ");
		writer.write(requestedAlias);
		writer.write(" = ");
		writer.write(alias);
		writer.write(";\n");
	}

	private void _writeNonrawCode(
			Map<AMDRequire, AMDRequire> amdRequiresMap,
			Map<ESImport, ESImport> esImportsMap,
			Collection<PortletData> portletDatas, Writer writer)
		throws IOException {

		for (PortletData portletData : portletDatas) {
			for (JSFragment jsFragment : portletData.getJSFragments()) {
				String code = jsFragment.getCode();

				if (Validator.isNull(code) || jsFragment.isRaw()) {
					continue;
				}

				List<AMDRequire> amdRequires = jsFragment.getAMDRequires();
				List<String> auiUses = jsFragment.getAUIUses();

				boolean legacyJSFragment = false;

				if (!amdRequires.isEmpty() || !auiUses.isEmpty()) {
					legacyJSFragment = true;
				}

				if (legacyJSFragment) {
					writer.write("(function() {\n");
				}
				else {
					writer.write("{\n");
				}

				for (AMDRequire fragmentAMDRequire : amdRequires) {
					AMDRequire amdRequire = amdRequiresMap.get(
						fragmentAMDRequire);

					_writeAliasConstant(
						amdRequire.getAlias(), fragmentAMDRequire.getAlias(),
						writer);
				}

				for (ESImport fragmentESImport : jsFragment.getESImports()) {
					ESImport esImport = esImportsMap.get(fragmentESImport);

					_writeAliasConstant(
						esImport.getAlias(), fragmentESImport.getAlias(),
						writer);
				}

				writer.write(code);

				if (!code.endsWith(StringPool.NEW_LINE)) {
					writer.write(StringPool.NEW_LINE);
				}

				if (legacyJSFragment) {
					writer.write("})();\n");
				}
				else {
					writer.write("}\n");
				}
			}
		}
	}

	private static final Pattern _whitespacePattern = Pattern.compile("\\s+");
	private static final long serialVersionUID = 1L;

	private final ConcurrentMap<String, PortletData> _portletDataMap =
		new ConcurrentHashMap<>();

}