package com.tomatolive.eval;

import com.tomatolive.auth.JwtService;
import com.tomatolive.db.Role;
import com.tomatolive.db.UserEntity;
import com.tomatolive.db.UserRepository;
import com.tomatolive.eval.EvalDtos.*;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class EvalService {

    public static final String RIDER_GEO_KEY = "riders:geo";
    public static final String RIDER_ONLINE_PREFIX = "rider:online:";

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final StringRedisTemplate redisTemplate;

    public EvalService(UserRepository userRepository, JwtService jwtService, StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public SeedActorsResponse seedActors(SeedActorsRequest req) {
        int capacity = (req.riderCapacity() != null && req.riderCapacity() > 0) ? req.riderCapacity() : 2;
        double baseLat = req.near().lat();
        double baseLng = req.near().lng();

        List<RiderActor> riders = new ArrayList<>();
        for (int i = 0; i < req.riders(); i++) {
            UUID id = UUID.randomUUID();
            UserEntity rider = new UserEntity(id, Role.RIDER, "eval-rider-" + i, null, capacity);
            userRepository.save(rider);

            // Place near target coordinate with tiny jitter so KNN works out of the box
            double jitterLat = baseLat + (i % 10) * 0.0005;
            double jitterLng = baseLng + (i / 10) * 0.0005;
            redisTemplate.opsForGeo().add(RIDER_GEO_KEY, new Point(jitterLng, jitterLat), id.toString());
            redisTemplate.opsForValue().set(RIDER_ONLINE_PREFIX + id, "1", Duration.ofSeconds(60));

            riders.add(new RiderActor(id, jwtService.generateToken(id, Role.RIDER), capacity));
        }

        List<BasicActor> restaurants = new ArrayList<>();
        for (int i = 0; i < req.restaurants(); i++) {
            UUID id = UUID.randomUUID();
            UserEntity restaurant = new UserEntity(id, Role.RESTAURANT, "eval-restaurant-" + i, null, 0);
            userRepository.save(restaurant);
            restaurants.add(new BasicActor(id, jwtService.generateToken(id, Role.RESTAURANT)));
        }

        List<BasicActor> customers = new ArrayList<>();
        for (int i = 0; i < req.customers(); i++) {
            UUID id = UUID.randomUUID();
            UserEntity customer = new UserEntity(id, Role.CUSTOMER, "eval-customer-" + i, null, 0);
            userRepository.save(customer);
            customers.add(new BasicActor(id, jwtService.generateToken(id, Role.CUSTOMER)));
        }

        return new SeedActorsResponse(riders, restaurants, customers);
    }
}