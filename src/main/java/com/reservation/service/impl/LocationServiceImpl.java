package com.reservation.service.impl;

import com.reservation.entity.Hotel;
import com.reservation.mapper.HotelMapper;
import com.reservation.service.LocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LocationServiceImpl implements LocationService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private HotelMapper hotelMapper;

    public static final String HOTEL_GEO_KEY = "locations:hotel";

    @Override
    @PostConstruct
    public void preloadHotelLocations() {
        List<Hotel> hotels = hotelMapper.findAllWithLocation();
        if (hotels.isEmpty()) {
            return;
        }
        Map<String, Point> hotelLocations = hotels.stream()
            .collect(Collectors.toMap(
                hotel -> hotel.getId().toString(),
                hotel -> new Point(hotel.getLongitude(), hotel.getLatitude())
            ));
        stringRedisTemplate.delete(HOTEL_GEO_KEY);
        stringRedisTemplate.opsForGeo().add(HOTEL_GEO_KEY, hotelLocations);
    }
}
