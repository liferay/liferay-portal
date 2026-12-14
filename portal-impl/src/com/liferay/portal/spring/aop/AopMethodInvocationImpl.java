/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.aop;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.aop.AopMethodInvocation;
import com.liferay.portal.kernel.aop.ChainableMethodAdvice;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

/**
 * @author Shuyang Zhou
 */
public class AopMethodInvocationImpl implements AopMethodInvocation {

	@Override
	@SuppressWarnings("unchecked")
	public <T> T getAdviceMethodContext() {
		return (T)_adviceMethodContext;
	}

	@Override
	public Method getMethod() {
		return _method;
	}

	@Override
	public Object getThis() {
		return _target;
	}

	@Override
	public Object proceed(Object[] arguments) throws Throwable {
		if (_nextChainableMethodAdvice == null) {
			return _targetMethodHandle.invokeExact(arguments);
		}

		return _nextChainableMethodAdvice.invoke(
			_nextAopMethodInvocation, arguments);
	}

	@Override
	public String toString() {
		if (_toString != null) {
			return _toString;
		}

		Class<?>[] parameterTypes = _method.getParameterTypes();

		StringBundler sb = new StringBundler((parameterTypes.length * 2) + 6);

		Class<?> declaringClass = _method.getDeclaringClass();

		sb.append(declaringClass.getName());

		sb.append(StringPool.PERIOD);
		sb.append(_method.getName());
		sb.append(StringPool.OPEN_PARENTHESIS);

		for (Class<?> parameterType : parameterTypes) {
			sb.append(parameterType.getName());

			sb.append(StringPool.COMMA);
		}

		if (parameterTypes.length > 0) {
			sb.setIndex(sb.index() - 1);
		}

		sb.append(StringPool.CLOSE_PARENTHESIS);

		sb.append(StringPool.AT);

		Class<?> targetClass = _target.getClass();

		sb.append(targetClass.getName());

		_toString = sb.toString();

		return _toString;
	}

	protected AopMethodInvocationImpl(
		Object target, Method method, Object adviceMethodContext,
		ChainableMethodAdvice nextChainableMethodAdvice,
		AopMethodInvocation nextAopMethodInvocation) {

		_target = target;
		_method = method;
		_adviceMethodContext = adviceMethodContext;
		_nextChainableMethodAdvice = nextChainableMethodAdvice;
		_nextAopMethodInvocation = nextAopMethodInvocation;

		if (nextChainableMethodAdvice == null) {
			_targetMethodHandle = _createTargetMethodHandle(target, method);
		}
		else {
			_targetMethodHandle = null;
		}
	}

	private MethodHandle _createTargetMethodHandle(
		Object target, Method method) {

		try {
			MethodHandles.Lookup lookup = ReflectionUtil.getImplLookup();

			MethodHandle methodHandle = lookup.unreflect(method);

			methodHandle = methodHandle.bindTo(target);

			methodHandle = methodHandle.asSpreader(
				Object[].class, method.getParameterCount());

			return methodHandle.asType(
				MethodType.methodType(Object.class, Object[].class));
		}
		catch (IllegalAccessException illegalAccessException) {
			return ReflectionUtil.throwException(illegalAccessException);
		}
	}

	private final Object _adviceMethodContext;
	private final Method _method;
	private final AopMethodInvocation _nextAopMethodInvocation;
	private final ChainableMethodAdvice _nextChainableMethodAdvice;
	private final Object _target;
	private final MethodHandle _targetMethodHandle;
	private String _toString;

}