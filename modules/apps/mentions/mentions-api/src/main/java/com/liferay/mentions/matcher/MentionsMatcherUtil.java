/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.mentions.matcher;

import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Adolfo Pérez
 */
public class MentionsMatcherUtil {

	public static String getScreenNameRegularExpression() {
		return _SCREEN_NAME_REGULAR_EXPRESSION;
	}

	public static Iterable<String> match(String content) {
		return new MentionsIterable(_pattern.matcher(content));
	}

	private static final String _SCREEN_NAME_REGULAR_EXPRESSION;

	private static final Pattern _pattern;

	static {
		String specialCharacters = PropsUtil.get(
			PropsKeys.USERS_SCREEN_NAME_SPECIAL_CHARACTERS);

		String quotedSpecialCharacters = StringUtil.replace(
			specialCharacters,
			new char[] {
				CharPool.AMPERSAND, CharPool.CARET, CharPool.CLOSE_BRACKET,
				CharPool.DASH, CharPool.OPEN_BRACKET
			},
			new String[] {"\\&", "\\^", "\\]", "\\-", "\\["});

		_SCREEN_NAME_REGULAR_EXPRESSION = String.format(
			"(?:\\w|[%s])(?:\\w|\\d|[%s])*", quotedSpecialCharacters,
			quotedSpecialCharacters);

		_pattern = Pattern.compile(
			String.format(
				"(?:\\s|^|\\]|>)(?:@|&#64;)(%s)(?=[<\\[\\s]|$)",
				_SCREEN_NAME_REGULAR_EXPRESSION));
	}

	private static class MentionsIterable implements Iterable<String> {

		public MentionsIterable(Matcher matcher) {
			_matcher = matcher;
		}

		@Override
		public Iterator<String> iterator() {
			_matcher.reset();

			return new MentionsIterator(_matcher);
		}

		private final Matcher _matcher;

	}

	private static class MentionsIterator implements Iterator<String> {

		public MentionsIterator(Matcher matcher) {
			_matcher = matcher;
		}

		@Override
		public boolean hasNext() {
			if (_hasNext == null) {
				_hasNext = _matcher.find();
			}

			return _hasNext;
		}

		@Override
		public String next() {
			if (_hasNext == null) {
				_hasNext = hasNext();
			}

			if (!_hasNext) {
				throw new NoSuchElementException();
			}

			_hasNext = null;

			return _matcher.group(1);
		}

		@Override
		public void remove() {
			throw new UnsupportedOperationException();
		}

		private Boolean _hasNext;
		private final Matcher _matcher;

	}

}