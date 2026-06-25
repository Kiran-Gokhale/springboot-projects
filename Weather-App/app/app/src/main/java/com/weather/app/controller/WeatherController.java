package com.weather.app.controller;

import com.weather.app.dto.WeatherForeCast;
import com.weather.app.dto.WeatherResponse;
import com.weather.app.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/weather")
@CrossOrigin
public class WeatherController {
    @Autowired
    private WeatherService weatherService;

    @GetMapping
    public String getWeatherData()
    {
        return weatherService.test();
    }

    @GetMapping("/{city}")
    public WeatherResponse getData(@PathVariable String city)
    {
        return weatherService.getData(city);
    }
    @GetMapping("/forecast")
    public WeatherForeCast getWeatherForeCast(@RequestParam String city, @RequestParam int days)
    {
        return weatherService.getForeCast(city,days);
    }

}
