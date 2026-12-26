package com.tomatolive.location;

import com.tomatolive.location.LocationDtos.LocationAckResponse;
import com.tomatolive.location.LocationDtos.NearbyRider;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LocationService {

    public static final String GEO_KEY = "riders:geo";
    public static final String ONLINE_KEY_PREFIX = "rider:online:";
    public static final long ONLINE_TTL_SECONDS = 60L;

    private final StringRedisTemplate redisTemplate;

    public LocationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public LocationAckResponse updateLocation(UUID riderId, double lat, double lng) {
        String member = riderId.toString();
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
        geoOps.add(GEO_KEY, new Point(lng, lat), member);

        String onlineKey = ONLINE_KEY_PREFIX + member;
        redisTemplate.opsForValue().set(onlineKey, "1", Duration.ofSeconds(ONLINE_TTL_SECONDS));

        return new LocationAckResponse("updated", riderId, lat, lng, ONLINE_TTL_SECONDS);
    }

    public boolean isRiderOnline(UUID riderId) {
        Boolean exists = redisTemplate.hasKey(ONLINE_KEY_PREFIX + riderId);
        return Boolean.TRUE.equals(exists);
    }

    public Optional<Point> getRiderPosition(UUID riderId) {
        List<Point> positions = redisTemplate.opsForGeo().position(GEO_KEY, riderId.toString());
        if (positions == null || positions.isEmpty() || positions.get(0) == null) {
            return Optional.empty();
        }
        return Optional.of(positions.get(0));
    }

    public List<NearbyRider> findNearbyActiveRiders(double lat, double lng, double radiusKm, int limit) {
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();

        RedisGeoCommands.GeoSearchCommandArgs args = RedisGeoCommands.GeoSearchCommandArgs
                .newGeoSearchArgs()
                .includeCoordinates()
                .includeDistance()
                .sortAscending()
                .limit(Math.max(limit * 3, 20));

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = geoOps.search(
                GEO_KEY,
                GeoReference.fromCoordinate(lng, lat),
                new Distance(radiusKm, Metrics.KILOMETERS),
                args
        );

        if (results == null) {
            return List.of();
        }

        List<NearbyRider> active = new ArrayList<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : results) {
            String member = result.getContent().getName();
            UUID riderId;
            try {
                riderId = UUID.fromString(member);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            if (!isRiderOnline(riderId)) {
                continue;
            }

            Point pt = result.getContent().getPoint();
            double distKm = result.getDistance() != null ? result.getDistance().getValue() : 0.0;
            active.add(new NearbyRider(
                    riderId,
                    pt != null ? pt.getY() : lat,
                    pt != null ? pt.getX() : lng,
                    distKm
            ));

            if (active.size() >= limit) {
                break;
            }
        }
        return active;
    }
}