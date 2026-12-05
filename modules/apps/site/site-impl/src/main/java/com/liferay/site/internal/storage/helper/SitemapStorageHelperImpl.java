/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.internal.storage.helper;

import com.liferay.document.library.kernel.store.DLStore;
import com.liferay.document.library.kernel.store.DLStoreRequest;
import com.liferay.document.library.kernel.store.Store;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.PortalCacheHelperUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.site.storage.helper.SitemapStorageHelper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Cheryl Tang
 */
@Component(service = SitemapStorageHelper.class)
public class SitemapStorageHelperImpl implements SitemapStorageHelper {

	@Override
	public void deleteSitemap(
			long companyId, long groupId, String childSitemapKey, int page)
		throws PortalException {

		_deleteFile(
			companyId, _getSitemapFileName(groupId, childSitemapKey, page));
	}

	@Override
	public void deleteSitemaps(long companyId) throws PortalException {
		_deleteFiles(companyId, _getDirName());

		String lastRegenerateSitemapDateFileName =
			_getLastRegenerateSitemapDateFileName();

		if (_dlStore.hasFile(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName, Store.VERSION_DEFAULT)) {

			_dlStore.deleteFile(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName);
		}
	}

	@Override
	public void deleteSitemaps(long companyId, long groupId)
		throws PortalException {

		_deleteFiles(companyId, _getDirName(groupId));
	}

	@Override
	public void deleteSitemaps(
			long companyId, long groupId, String childSitemapKey)
		throws PortalException {

		_deleteFiles(companyId, _getDirName(groupId, childSitemapKey));
	}

	@Override
	public Date getLastRegenerateSitemapDate(long companyId)
		throws PortalException {

		String lastRegenerateSitemapDateFileName =
			_getLastRegenerateSitemapDateFileName();

		if (!_dlStore.hasFile(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName, Store.VERSION_DEFAULT)) {

			return null;
		}

		try (InputStream inputStream = _dlStore.getFileAsStream(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName, Store.VERSION_DEFAULT)) {

			return new Date(GetterUtil.getLong(StringUtil.read(inputStream)));
		}
		catch (IOException ioException) {
			throw new PortalException(ioException);
		}
	}

	@Override
	public Map<String, Integer> getPageCountsByChildSitemapKey(
			long companyId, long groupId)
		throws PortalException {

		Map<String, Integer> pageCountsByChildSitemapKey = new HashMap<>();

		String dirName = _getDirName(groupId);

		for (String fileName :
				_dlStore.getFileNames(
					companyId, CompanyConstants.SYSTEM, dirName)) {

			int index = fileName.lastIndexOf(CharPool.SLASH);

			if (index <= dirName.length()) {
				continue;
			}

			pageCountsByChildSitemapKey.merge(
				fileName.substring(dirName.length() + 1, index), 1,
				Integer::sum);
		}

		return pageCountsByChildSitemapKey;
	}

	@Override
	public InputStream getSitemapInputStream(long companyId, long groupId)
		throws PortalException {

		return _getFileInputStream(companyId, _getSitemapFileName(groupId));
	}

	@Override
	public InputStream getSitemapInputStream(
			long companyId, long groupId, String childSitemapKey, int page)
		throws PortalException {

		return _getFileInputStream(
			companyId, _getSitemapFileName(groupId, childSitemapKey, page));
	}

	@Override
	public boolean hasSitemapFile(long companyId, long groupId)
		throws PortalException {

		return _hasFile(companyId, _getSitemapFileName(groupId));
	}

	@Override
	public boolean hasSitemapFile(
			long companyId, long groupId, String childSitemapKey, int page)
		throws PortalException {

		return _hasFile(
			companyId, _getSitemapFileName(groupId, childSitemapKey, page));
	}

	@Override
	public boolean hasSitemapFiles(long companyId) throws PortalException {
		return ArrayUtil.isNotEmpty(
			_dlStore.getFileNames(
				companyId, CompanyConstants.SYSTEM, _getDirName()));
	}

	@Override
	public void storeLastRegenerateSitemapDateFile(long companyId)
		throws PortalException {

		String lastRegenerateSitemapDateFileName =
			_getLastRegenerateSitemapDateFileName();

		if (_dlStore.hasFile(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName, Store.VERSION_DEFAULT)) {

			_dlStore.deleteFile(
				companyId, CompanyConstants.SYSTEM,
				lastRegenerateSitemapDateFileName);
		}

		_storeSitemapFile(
			companyId, lastRegenerateSitemapDateFileName,
			String.valueOf(System.currentTimeMillis()));
	}

	@Override
	public void storeSitemapFile(long companyId, long groupId, String xml)
		throws PortalException {

		_storeSitemapFile(companyId, _getSitemapFileName(groupId), xml);
	}

	@Override
	public void storeSitemapFile(
			long companyId, long groupId, String childSitemapKey, int page,
			String xml)
		throws PortalException {

		_storeSitemapFile(
			companyId, _getSitemapFileName(groupId, childSitemapKey, page),
			xml);
	}

	@Activate
	protected void activate() {
		_portalCache = (PortalCache<String, byte[]>)_multiVMPool.getPortalCache(
			SitemapStorageHelperImpl.class.getName());
	}

	@Deactivate
	protected void deactivate() {
		_multiVMPool.removePortalCache(
			SitemapStorageHelperImpl.class.getName());
	}

	private void _deleteFile(long companyId, String fileName)
		throws PortalException {

		_dlStore.deleteFile(companyId, CompanyConstants.SYSTEM, fileName);

		_portalCache.remove(_getPortalCacheKey(companyId, fileName));
	}

	private void _deleteFiles(long companyId, String dirName)
		throws PortalException {

		for (String fileName :
				_dlStore.getFileNames(
					companyId, CompanyConstants.SYSTEM, dirName)) {

			try {
				_deleteFile(companyId, fileName);
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(exception);
				}
			}
		}
	}

	private String _getDirName() {
		return "sitemaps";
	}

	private String _getDirName(long groupId) {
		return "sitemaps/" + groupId;
	}

	private String _getDirName(long groupId, String childSitemapKey) {
		return StringBundler.concat(
			"sitemaps/", groupId, StringPool.SLASH, childSitemapKey);
	}

	private InputStream _getFileInputStream(long companyId, String fileName)
		throws PortalException {

		String portalCacheKey = _getPortalCacheKey(companyId, fileName);

		byte[] bytes = _portalCache.get(portalCacheKey);

		if (bytes != null) {
			return new ByteArrayInputStream(bytes);
		}

		if (_dlStore.getFileSize(companyId, CompanyConstants.SYSTEM, fileName) >
				_MAX_PORTAL_CACHE_FILE_SIZE) {

			return _dlStore.getFileAsStream(
				companyId, CompanyConstants.SYSTEM, fileName,
				Store.VERSION_DEFAULT);
		}

		try (InputStream inputStream = _dlStore.getFileAsStream(
				companyId, CompanyConstants.SYSTEM, fileName,
				Store.VERSION_DEFAULT)) {

			bytes = FileUtil.getBytes(inputStream);
		}
		catch (IOException ioException) {
			throw new PortalException(ioException);
		}

		PortalCacheHelperUtil.putWithoutReplicator(
			_portalCache, portalCacheKey, bytes);

		return new ByteArrayInputStream(bytes);
	}

	private String _getLastRegenerateSitemapDateFileName() {
		return "sitemap-metadata/last-regenerate-sitemap-date";
	}

	private String _getPortalCacheKey(long companyId, String fileName) {
		return StringBundler.concat(companyId, StringPool.SLASH, fileName);
	}

	private String _getSitemapFileName(long groupId) {
		return StringBundler.concat("sitemaps/", groupId, "/sitemap-index.xml");
	}

	private String _getSitemapFileName(
		long groupId, String childSitemapKey, int page) {

		return StringBundler.concat(
			"sitemaps/", groupId, StringPool.SLASH, childSitemapKey,
			StringPool.SLASH, page, ".xml");
	}

	private boolean _hasFile(long companyId, String fileName)
		throws PortalException {

		if (_portalCache.get(_getPortalCacheKey(companyId, fileName)) != null) {
			return true;
		}

		return _dlStore.hasFile(
			companyId, CompanyConstants.SYSTEM, fileName,
			Store.VERSION_DEFAULT);
	}

	private void _storeSitemapFile(long companyId, String fileName, String xml)
		throws PortalException {

		byte[] bytes = xml.getBytes(StandardCharsets.UTF_8);

		DLStoreRequest dlStoreRequest = DLStoreRequest.builder(
			companyId, CompanyConstants.SYSTEM, fileName
		).size(
			bytes.length
		).versionLabel(
			Store.VERSION_DEFAULT
		).build();

		_dlStore.addFile(dlStoreRequest, bytes);

		_portalCache.remove(_getPortalCacheKey(companyId, fileName));
	}

	private static final long _MAX_PORTAL_CACHE_FILE_SIZE = 1024 * 1024;

	private static final Log _log = LogFactoryUtil.getLog(
		SitemapStorageHelperImpl.class);

	@Reference
	private DLStore _dlStore;

	@Reference
	private MultiVMPool _multiVMPool;

	private PortalCache<String, byte[]> _portalCache;

}