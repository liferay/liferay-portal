/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.geolocation;

import co.elastic.clients.elasticsearch._types.GeoBounds;
import co.elastic.clients.elasticsearch._types.GeoHashLocation;
import co.elastic.clients.elasticsearch._types.GeoLocation;
import co.elastic.clients.elasticsearch._types.LatLonGeoLocation;
import co.elastic.clients.elasticsearch._types.TopLeftBottomRightGeoBounds;
import co.elastic.clients.elasticsearch._types.query_dsl.GeoExecution;

import com.liferay.portal.search.geolocation.DistanceUnit;
import com.liferay.portal.search.geolocation.GeoDistance;
import com.liferay.portal.search.geolocation.GeoDistanceType;
import com.liferay.portal.search.geolocation.GeoLocationPoint;
import com.liferay.portal.search.query.geolocation.GeoExecType;
import com.liferay.portal.search.query.geolocation.GeoValidationMethod;

/**
 * @author Michael C. Han
 * @author Petteri Karttunen
 */
public class GeoTranslatorUtil {

	public static GeoBounds toGeoBounds(
		GeoLocationPoint topLeftGeoLocationPoint,
		GeoLocationPoint bottomRightGeoLocationPoint) {

		TopLeftBottomRightGeoBounds tlbr = TopLeftBottomRightGeoBounds.of(
			topLeftBottomRightGeoBounds ->
				topLeftBottomRightGeoBounds.bottomRight(
					translateGeoLocationPoint(bottomRightGeoLocationPoint)
				).topLeft(
					translateGeoLocationPoint(topLeftGeoLocationPoint)
				));

		return GeoBounds.of(geoBounds -> geoBounds.tlbr(tlbr));
	}

	public static String toStringWithUnit(GeoDistance geoDistance) {
		co.elastic.clients.elasticsearch._types.DistanceUnit distanceUnit =
			translateDistanceUnit(geoDistance.getDistanceUnit());

		return geoDistance.getDistance() + distanceUnit.jsonValue();
	}

	public static co.elastic.clients.elasticsearch._types.DistanceUnit
		translateDistanceUnit(DistanceUnit distanceUnit) {

		if (distanceUnit == DistanceUnit.CENTIMETERS) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.
				Centimeters;
		}
		else if (distanceUnit == DistanceUnit.FEET) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.Feet;
		}
		else if (distanceUnit == DistanceUnit.INCHES) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.Inches;
		}
		else if (distanceUnit == DistanceUnit.KILOMETERS) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.
				Kilometers;
		}
		else if (distanceUnit == DistanceUnit.METERS) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.Meters;
		}
		else if (distanceUnit == DistanceUnit.MILES) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.Miles;
		}
		else if (distanceUnit == DistanceUnit.MILLIMETERS) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.
				Millimeters;
		}
		else if (distanceUnit == DistanceUnit.YARDS) {
			return co.elastic.clients.elasticsearch._types.DistanceUnit.Yards;
		}

		throw new IllegalArgumentException(
			"Invalid distance unit: " + distanceUnit);
	}

	public static co.elastic.clients.elasticsearch._types.GeoDistanceType
		translateGeoDistanceType(GeoDistanceType geoDistanceType) {

		if (geoDistanceType == GeoDistanceType.ARC) {
			return co.elastic.clients.elasticsearch._types.GeoDistanceType.Arc;
		}
		else if (geoDistanceType == GeoDistanceType.PLANE) {
			return co.elastic.clients.elasticsearch._types.GeoDistanceType.
				Plane;
		}

		throw new IllegalArgumentException(
			"Invalid geodistance type: " + geoDistanceType);
	}

	public static GeoExecution translateGeoExecType(GeoExecType geoExecType) {
		if (geoExecType == GeoExecType.INDEXED) {
			return GeoExecution.Indexed;
		}
		else if (geoExecType == GeoExecType.MEMORY) {
			return GeoExecution.Memory;
		}

		throw new IllegalArgumentException(
			"Invalid geoexec type " + geoExecType);
	}

	public static GeoLocation translateGeoLocationPoint(
		com.liferay.portal.kernel.search.geolocation.GeoLocationPoint
			geoLocationPoint) {

		return GeoLocation.of(
			geolocation -> geolocation.latlon(
				LatLonGeoLocation.of(
					latLonGeoLocation -> latLonGeoLocation.lat(
						geoLocationPoint.getLatitude()
					).lon(
						geoLocationPoint.getLongitude()
					))));
	}

	public static GeoLocation translateGeoLocationPoint(
		GeoLocationPoint geoLocationPoint) {

		if (geoLocationPoint.getGeoHash() != null) {
			return GeoLocation.of(
				geolocation -> geolocation.geohash(
					GeoHashLocation.of(
						geoHashLocation -> geoHashLocation.geohash(
							geoLocationPoint.getGeoHash()))));
		}
		else if ((geoLocationPoint.getLatitude() != null) &&
				 (geoLocationPoint.getLongitude() != null)) {

			return GeoLocation.of(
				geolocation -> geolocation.latlon(
					LatLonGeoLocation.of(
						latLonGeoLocation -> latLonGeoLocation.lat(
							geoLocationPoint.getLatitude()
						).lon(
							geoLocationPoint.getLongitude()
						))));
		}

		throw new UnsupportedOperationException();
	}

	public static
		co.elastic.clients.elasticsearch._types.query_dsl.GeoValidationMethod
			translateGeoValidationMethod(
				GeoValidationMethod geoValidationMethod) {

		if (geoValidationMethod == GeoValidationMethod.COERCE) {
			return co.elastic.clients.elasticsearch._types.query_dsl.
				GeoValidationMethod.Coerce;
		}
		else if (geoValidationMethod == GeoValidationMethod.IGNORE_MALFORMED) {
			return co.elastic.clients.elasticsearch._types.query_dsl.
				GeoValidationMethod.IgnoreMalformed;
		}
		else if (geoValidationMethod == GeoValidationMethod.STRICT) {
			return co.elastic.clients.elasticsearch._types.query_dsl.
				GeoValidationMethod.Strict;
		}

		throw new IllegalArgumentException(
			"Invalid geo validation method " + geoValidationMethod);
	}

}