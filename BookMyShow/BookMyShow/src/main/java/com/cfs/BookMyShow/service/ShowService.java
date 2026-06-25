package com.cfs.BookMyShow.service;

import com.cfs.BookMyShow.dto.*;
import com.cfs.BookMyShow.dto.ShowDTO;
import com.cfs.BookMyShow.exception.ResourceNotFoundException;
import com.cfs.BookMyShow.model.Movie;
import com.cfs.BookMyShow.model.Screen;
import com.cfs.BookMyShow.model.Show;
import com.cfs.BookMyShow.model.ShowSeat;
import com.cfs.BookMyShow.repository.MovieRepository;
import com.cfs.BookMyShow.repository.ScreenRepository;
import com.cfs.BookMyShow.repository.ShowRepository;
import com.cfs.BookMyShow.repository.ShowSeatRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ShowService {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ScreenRepository screenRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    public ShowDTO creteShow(ShowDTO showDTO)
    {
        Show show=new Show();
        Movie movie=movieRepository.findById(showDTO.getMovie().getId())
                .orElseThrow(()-> new ResourceNotFoundException("Movie Not Found"));

        Screen screen=screenRepository.findById(showDTO.getScreen().getId())
                .orElseThrow(()-> new ResourceNotFoundException("Screen Not Found"));

        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartTime(showDTO.getStartTime());
        show.setEndTime(showDTO.getEndTime());

        Show savedShow=showRepository.save(show);

        List<ShowSeat> availableSeats=
                showSeatRepository.findByShowIdAndStatus(savedShow.getId(),"AVAILABLE");
        return mapToDTO(savedShow,availableSeats);
    }

    public ShowDTO getShowById(Long id)
    {
        Show show=showRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Show not found  with id: "+id));
        List<ShowSeat> availableSeats=
            showSeatRepository.findByShowIdAndStatus(show.getId(),"AVAILABLE");
        return mapToDTO(show,availableSeats);
    }

    public List<ShowDTO> getAllShows()
    {
        List<Show> shows=showRepository.findAll();
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepository.findByShowIdAndStatus(show.getId(), "AVAILABLE");
                    return mapToDTO(show,availableSeats);
                })
                .collect(Collectors.toList());
    }

    public List<ShowDTO> getShowsByMovie(Long movieId)
    {
        List<Show> shows=showRepository.findByMovieId(movieId);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepository.findByShowIdAndStatus(show.getId(), "AVAILABLE");
                    return mapToDTO(show,availableSeats);
                })
                .collect(Collectors.toList());
    }

    public List<ShowDTO> getShowsByMovieAndCity(Long movieId,String city)
    {
        List<Show> shows=showRepository.findByMovie_IdAndScreen_Theater_City(movieId,city);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepository.findByShowIdAndStatus(show.getId(), "AVAILABLE");
                    return mapToDTO(show,availableSeats);
                })
                .collect(Collectors.toList());
    }

    public List<ShowDTO> getShowsByDateRange(LocalDateTime startDate, LocalDateTime endDate)
    {
        List<Show> shows=showRepository.findByStartTimeBetween(startDate,endDate);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepository.findByShowIdAndStatus(show.getId(), "AVAILABLE");
                    return mapToDTO(show,availableSeats);
                })
                .collect(Collectors.toList());
    }

    private ShowDTO mapToDTO(Show show,List<ShowSeat> availableSeats)
    {
        ShowDTO showDTO= new ShowDTO();
        showDTO.setId(show.getId());
        showDTO.setStartTime(show.getStartTime());
        showDTO.setEndTime(show.getEndTime());

        showDTO.setMovie(new MovieDTO(
                show.getMovie().getId(),
                show.getMovie().getTitle(),
                show.getMovie().getDescription(),
                show.getMovie().getLanguage(),
                show.getMovie().getGenre(),
                show.getMovie().getDurationMins(),
                show.getMovie().getReleaseDate(),
                show.getMovie().getPosterUrl()
        ));

        TheaterDTO theaterDTO=new TheaterDTO(
                show.getScreen().getTheater().getId(),
                show.getScreen().getTheater().getName(),
                show.getScreen().getTheater().getAddress(),
                show.getScreen().getTheater().getCity(),
                show.getScreen().getTheater().getTotalScreen()
        );

        showDTO.setScreen(new ScreenDTO(
                show.getScreen().getId(),
                show.getScreen().getName(),
                show.getScreen().getTotalSeats(),
                theaterDTO
        ));

    List<ShowSeatDTO> seatDTOs= availableSeats.stream()
                .map(seat->{
                    ShowSeatDTO seatDTO=new ShowSeatDTO();
                    seatDTO.setId(seat.getId());
                    seatDTO.setStatus(seat.getStatus());
                    seatDTO.setPrice(seat.getPrice());

                    SeatDTO baseSeatDTO=new SeatDTO();
                    baseSeatDTO.setId(seat.getSeat().getId());
                    baseSeatDTO.setSeatNumber(seat.getSeat().getSeatNumber());
                    baseSeatDTO.setSeatType(seat.getSeat().getSeatType());
                    baseSeatDTO.setBasePrice(seat.getSeat().getBasePrice());
                    seatDTO.setSeat(baseSeatDTO);
                    return seatDTO;
                })
                .collect(Collectors.toList());

        showDTO.setAvailableSeats(seatDTOs);
        return showDTO;
    }
}
