package com.cfs.BookMyShow.service;

import com.cfs.BookMyShow.dto.TheaterDTO;
import com.cfs.BookMyShow.exception.ResourceNotFoundException;
import com.cfs.BookMyShow.model.Theater;
import com.cfs.BookMyShow.repository.TheaterRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TheaterService {

    private TheaterRepository theaterRepository;



    public TheaterDTO createTheater(TheaterDTO theaterDTO)
    {
        Theater theater=mapToEntity(theaterDTO);
        Theater savedTheater = theaterRepository.save(theater);
        return mapToDTO(savedTheater);
    }

    public TheaterDTO getTheaterById(Long id)
    {
        Theater theater=theaterRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("Theater not found with id: "+id));
        return mapToDTO(theater);
    }

    private List<TheaterDTO> getAllTheaters()
    {
        List<Theater> theaters=theaterRepository.findAll();
        return theaters.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private List<TheaterDTO> getAllTheaterByCity(String city)
    {
        List<Theater> theaters=theaterRepository.findByCity(city);
        return theaters.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //update theater
    //delete theater

    private TheaterDTO mapToDTO(Theater theater) {
        TheaterDTO theaterDTO=new TheaterDTO();
        theaterDTO.setId(theater.getId());
        theaterDTO.setName(theater.getName());
        theaterDTO.setCity(theater.getCity());
        theaterDTO.setAddress(theater.getAddress());
        theaterDTO.setTotalScreen(theater.getTotalScreen());
        return theaterDTO;
    }

    private Theater mapToEntity(TheaterDTO theaterDTO) {
        Theater theater=new Theater();
        theater.setName(theaterDTO.getName());
        theater.setAddress(theaterDTO.getAddress());
        theater.setCity(theaterDTO.getCity());
        theaterDTO.setTotalScreen(theater.getTotalScreen());
        return theater;
    }
}
