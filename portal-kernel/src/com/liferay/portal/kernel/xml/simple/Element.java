/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.xml.simple;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.HtmlUtil;

import java.util.LinkedList;

/**
 * @author Shuyang Zhou
 * @author Brian Wing Shun Chan
 */
public class Element {

	public Element(Element parentElement, String name) {
		this(parentElement, name, null);
	}

	public Element(Element parentElement, String name, String text) {
		this(
			parentElement._elementStack, name, parentElement, parentElement._sb,
			text);

		if (parentElement._elementClosed) {
			throw new IllegalArgumentException("Parent element is closed");
		}

		_appendChildElement();
	}

	public Element(String name) {
		this(name, null, true);
	}

	public Element(String name, boolean addHeader) {
		this(name, null, addHeader);
	}

	public Element(String name, String text) {
		this(name, text, true);
	}

	public Element(String name, String text, boolean addHeader) {
		this(new LinkedList<>(), name, null, new StringBundler(), text);

		if (addHeader) {
			_sb.append(_XML_HEADER);
		}

		_openElement(this);
	}

	public void addAttribute(String name, String value) {
		if (_openTagClosed) {
			throw new IllegalStateException("Element is closed");
		}

		_sb.append(StringPool.SPACE);
		_sb.append(name);
		_sb.append(_EQUAL_QUOTE);
		_sb.append(value);
		_sb.append(StringPool.QUOTE);
	}

	public Element addElement(String name) {
		return addElement(name, null);
	}

	public Element addElement(String name, boolean text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, double text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, float text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, int text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, long text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, Object text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, short text) {
		return addElement(name, String.valueOf(text));
	}

	public Element addElement(String name, String text) {
		return new Element(this, name, text);
	}

	public String getName() {
		return _name;
	}

	public Element getParentElement() {
		return _parentElement;
	}

	public String getText() {
		return _text;
	}

	public boolean isRootElement() {
		if (_parentElement == null) {
			return true;
		}

		return false;
	}

	public String toXMLString() {
		if (_parentElement != null) {
			throw new IllegalStateException(
				"XML string can only generated from a root element");
		}

		if (_xmlString == null) {
			_flushPendingOpenElements();

			_xmlString = _sb.toString();
		}

		return _xmlString;
	}

	private Element(
		LinkedList<Element> elementStack, String name, Element parentElement,
		StringBundler sb, String text) {

		_elementStack = elementStack;
		_name = name;
		_parentElement = parentElement;
		_sb = sb;

		_text = _formatText(text);
	}

	private void _appendChildElement() {
		Element topElement = _elementStack.getLast();

		while ((topElement != _parentElement) && (topElement != null)) {

			// Close previous sibling elements

			_closeElement(topElement);

			_elementStack.removeLast();

			topElement = _elementStack.getLast();
		}

		if (topElement == _parentElement) {

			// Append current element to its parent

			_closeOpenTag(topElement);

			_openElement(this);
		}
		else {
			throw new IllegalArgumentException(
				"The parent element does not exist");
		}
	}

	private void _closeElement(Element element) {
		_closeOpenTag(element);

		_sb.append(_CLOSE_PRE);
		_sb.append(element._name);
		_sb.append(_CLOSE_POST);

		element._elementClosed = true;
	}

	private void _closeOpenTag(Element element) {
		if (element._openTagClosed == false) {
			_sb.append(_OPEN_POST);

			if (element._text != null) {
				_sb.append(element._text);
			}

			element._openTagClosed = true;
		}
	}

	private void _flushPendingOpenElements() {
		while (!_elementStack.isEmpty()) {
			_closeElement(_elementStack.removeLast());
		}
	}

	private String _formatText(String text) {
		return HtmlUtil.escape(text);
	}

	private void _openElement(Element element) {
		_sb.append(_OPEN_PRE);
		_sb.append(element._name);

		_elementStack.addLast(element);
	}

	private static final String _CLOSE_POST = ">";

	private static final String _CLOSE_PRE = "</";

	private static final String _EQUAL_QUOTE = "=\"";

	private static final String _OPEN_POST = ">";

	private static final String _OPEN_PRE = "<";

	private static final String _XML_HEADER =
		"<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";

	private boolean _elementClosed;
	private final LinkedList<Element> _elementStack;
	private final String _name;
	private boolean _openTagClosed;
	private final Element _parentElement;
	private final StringBundler _sb;
	private final String _text;
	private String _xmlString;

}