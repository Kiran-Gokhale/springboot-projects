package com.cfs.BookMyShow.service;


import com.cfs.BookMyShow.dto.*;
import com.cfs.BookMyShow.exception.ResourceNotFoundException;
import com.cfs.BookMyShow.exception.SeatUnavailableException;
import com.cfs.BookMyShow.model.*;
import com.cfs.BookMyShow.model.Screen;
import com.cfs.BookMyShow.repository.BookingRepository;
import com.cfs.BookMyShow.repository.ShowRepository;
import com.cfs.BookMyShow.repository.ShowSeatRepository;
import jakarta.annotation.Resource;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.config.ConfigDataResourceNotFoundException;
import org.springframework.stereotype.Service;
import com.cfs.BookMyShow.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BookingService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Transactional
    public BookingDTO createBooking(BookingRequestDTO bookingRequest)
    { User user= userRepository.findById(bookingRequest.getUserId())
            .orElseThrow(()->new ResourceNotFoundException("User Not Found"));

        Show show = showRepository.findById(bookingRequest.getShowId())
                .orElseThrow(()->new ResourceNotFoundException("Show Not Found"));

        List<ShowSeat> selectedSeats=showSeatRepository.findAllById(bookingRequest.getSeatIds());

        for(ShowSeat seat:selectedSeats)
        {
            if(!"AVAILABLE".equals(seat.getStatus()))
            {
                throw  new SeatUnavailableException("Seat "+seat.getSeat().getSeatNumber()+" is not available");
            }
            seat.setStatus("LOCKED");
        }
        showSeatRepository.saveAll(selectedSeats);

        Double totalAmount=selectedSeats.stream()
                .mapToDouble(ShowSeat::getPrice)
                .sum();

        //payment
        Payment payment=new Payment();
        payment.setAmount(totalAmount);
        payment.setPaymentTime(LocalDateTime.now());
        payment.setPaymentMethod(bookingRequest.getPaymentMethod());
        payment.setStatus("SUCCESS");
        payment.setTransactionId(UUID.randomUUID().toString());


        //booking
        Booking booking=new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setBookingTime(LocalDateTime.now());
        booking.setStatus("CONFIRMED");
        booking.setTotalAmount(totalAmount);
        booking.setBookingNumber(UUID.randomUUID().toString());
        booking.setPayment(payment);

        Booking saveBooking=bookingRepository.save(booking);

        selectedSeats.forEach(seat->
        {
            seat.setStatus("BOOKED");
            seat.setBooking(saveBooking);
        });
        showSeatRepository.saveAll(selectedSeats);
        return mapToBookingDTO(saveBooking,selectedSeats);
    }
    public BookingDTO getBookingById(Long id)
    {
        Booking booking=bookingRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Booking Not Found"));

       List<ShowSeat>seats=showSeatRepository.findAll()
               .stream()
               .filter(seat->seat.getBooking()!=null&&seat.getBooking().getId().equals(booking.getId()))
               .collect(Collectors.toList());
       return mapToBookingDTO(booking,seats);
    }

    public BookingDTO getBookingByNumber(String bookingNumber)
    {
        Booking booking=bookingRepository.findByBookingNumber(bookingNumber)
                .orElseThrow(()->new ResourceNotFoundException("Booking Not Found"));
        List<ShowSeat> seats=showSeatRepository.findAll()
                .stream().
                filter(seat->seat.getBooking()!=null && seat.getBooking().getId().equals(booking.getId()))
                .collect(Collectors.toList());
        return mapToBookingDTO(booking,seats);
    }
    private List<BookingDTO> getBookingByUserId(Long userId)
    {
        List<Booking> bookings = bookingRepository.findByUserId(userId);
        return bookings.stream()
                .map(booking -> {
                    List<ShowSeat> seats=showSeatRepository.findAll()
                            .stream().
                            filter(seat->seat.getBooking()!=null && seat.getBooking().getId().equals(booking.getId()))
                            .collect(Collectors.toList());
                    return mapToBookingDTO(booking,seats);
                })
                .collect(Collectors.toList());

    }
    public BookingDTO cancelBooking(Long id)
    {
        Booking booking=bookingRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Booking Not found"));

        booking.setStatus("CANCELLED");

        List<ShowSeat> seats=showSeatRepository.findAll()
                .stream()
                .filter(seat->seat.getBooking()!=null && seat.getBooking().getId().equals(booking.getId()))
                .collect(Collectors.toList());

        seats.forEach(seat->{
            seat.setStatus("AVAILABLE");
            seat.setBooking(null);
        });

        if (booking.getPayment()!=null)
        {
            booking.getPayment().setStatus("REFUNDED");
        }

        Booking updateBooking=bookingRepository.save(booking);
        showSeatRepository.saveAll(seats);
        return mapToBookingDTO(updateBooking,seats);

    }

    private BookingDTO mapToBookingDTO(Booking booking,List<ShowSeat>seats)
    {
        BookingDTO bookingDTO=new BookingDTO();
        bookingDTO.setId(booking.getId());
        bookingDTO.setBookingNumber(booking.getBookingNumber());
        bookingDTO.setBookingTime(booking.getBookingTime());
        bookingDTO.setStatus(booking.getStatus());
        bookingDTO.setTotalAmount(booking.getTotalAmount());

        UserDTO userDTO=new UserDTO();
        userDTO.setId(booking.getUser().getId());
        userDTO.setName(booking.getUser().getName());
        userDTO.setEmail(booking.getUser().getEmail());
        userDTO.setPhoneNumber(booking.getUser().getPhoneNumber());
        bookingDTO.setUser(userDTO);

        ShowDTO showDTO=new ShowDTO();
        showDTO.setId(booking.getShow().getId());
        showDTO.setStartTime(booking.getShow().getStartTime());
        showDTO.setEndTime(booking.getShow().getEndTime());

        MovieDTO movieDTO = new MovieDTO();
        movieDTO.setId(booking.getShow().getMovie().getId());
        movieDTO.setTitle(booking.getShow().getMovie().getTitle());
        movieDTO.setDescription(booking.getShow().getMovie().getDescription());
        movieDTO.setLanguage(booking.getShow().getMovie().getLanguage());
        movieDTO.setGenre(booking.getShow().getMovie().getGenre());
        movieDTO.setDurationMins(booking.getShow().getMovie().getDurationMins());
        movieDTO.setReleaseDate(booking.getShow().getMovie().getReleaseDate());
        movieDTO.setPosterUrl(booking.getShow().getMovie().getPosterUrl());
        showDTO.setMovie(movieDTO);



        ScreenDTO screenDTO=new ScreenDTO();
        screenDTO.setId(booking.getShow().getScreen().getId());
        screenDTO.setName(booking.getShow().getScreen().getName());
        screenDTO.setTotalSeats(booking.getShow().getScreen().getTotalSeats());


        TheaterDTO theaterDTO=new TheaterDTO();
        theaterDTO.setId(bookingDTO.getShow().getScreen().getTheater().getId());
        theaterDTO.setName(bookingDTO.getShow().getScreen().getTheater().getName());
        theaterDTO.setAddress(bookingDTO.getShow().getScreen().getTheater().getAddress());
        theaterDTO.setCity(bookingDTO.getShow().getScreen().getTheater().getCity());
        theaterDTO.setTotalScreen(bookingDTO.getShow().getScreen().getTheater().getTotalScreen());

        screenDTO.setTheater(theaterDTO);
        showDTO.setScreen(screenDTO);
        bookingDTO.setShow(showDTO);


        List<ShowSeatDTO> seatDTOs=seats.stream()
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
        bookingDTO.setSeats(seatDTOs);


        if(booking.getPayment()!=null)
        {
            PaymentDTO paymentDTO=new PaymentDTO();
            paymentDTO.setId(booking.getPayment().getId());
            paymentDTO.setAmount(booking.getPayment().getAmount());
            paymentDTO.setPaymentMethod(booking.getPayment().getPaymentMethod());
            paymentDTO.setPaymentTime(booking.getPayment().getPaymentTime());
            paymentDTO.setStatus(booking.getPayment().getStatus());
            paymentDTO.setTransactionId(booking.getPayment().getTransactionId());
            bookingDTO.setPayment(paymentDTO);
        }

        return bookingDTO;
    }

}
