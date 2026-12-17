package com.scriptwander.common;

/**
 * 经纬度距离计算（Haversine），用于相似点位提示与地理围栏展示
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS = 6371000.0;

    private GeoUtils() {
    }

    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS * Math.asin(Math.sqrt(a));
    }
}
