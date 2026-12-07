package com.cinechain.service;

import com.cinechain.dto.cinema.CinemaDto;
import com.cinechain.dto.cinema.CinemaRequest;
import com.cinechain.entity.Cinema;
import com.cinechain.entity.Hall;
import com.cinechain.entity.Seat;
import com.cinechain.enums.SeatType;
import com.cinechain.exception.ResourceNotFoundException;
import com.cinechain.repository.CinemaRepository;
import com.cinechain.repository.HallRepository;
import com.cinechain.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CinemaService {

    private final CinemaRepository cinemaRepository;
    private final HallRepository hallRepository;
    private final SeatRepository seatRepository;

    public List<CinemaDto> getAllCinemas() {
        return cinemaRepository.findAll().stream().map(CinemaDto::from).toList();
    }

    public CinemaDto getCinemaById(Long id) {
        Cinema cinema = cinemaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id: " + id));
        return CinemaDto.from(cinema);
    }

    @Transactional
    public CinemaDto createCinema(CinemaRequest request) {
        Cinema cinema = Cinema.builder()
                .name(request.getName())
                .address(request.getAddress())
                .city(request.getCity())
                .phone(request.getPhone())
                .email(request.getEmail())
                .imageUrl(request.getImageUrl())
                .build();
        Cinema savedCinema = cinemaRepository.save(cinema);

        // Automatically create an initial hall and its seats when a cinema is created
        int capacity = (request.getSeatCapacity() != null && request.getSeatCapacity() > 0)
                ? request.getSeatCapacity()
                : 80;
        String hallName = (request.getDefaultHallName() != null && !request.getDefaultHallName().isBlank())
                ? request.getDefaultHallName().trim()
                : "Hall 1 - Main";

        Hall defaultHall = Hall.builder()
                .name(hallName)
                .totalCapacity(capacity)
                .cinema(savedCinema)
                .build();
        Hall savedHall = hallRepository.save(defaultHall);
        generateSeatsForHall(savedHall, capacity);

        return CinemaDto.from(savedCinema);
    }

    private void generateSeatsForHall(Hall hall, int capacity) {
        int seatsPerRow = 8;
        int numRows = (int) Math.ceil((double) capacity / seatsPerRow);
        List<Seat> seats = new ArrayList<>(capacity);
        int created = 0;

        for (int r = 0; r < numRows && created < capacity; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            SeatType type = (r >= numRows - 2) ? SeatType.VIP : (r >= numRows / 2 ? SeatType.PREMIUM : SeatType.STANDARD);
            for (int num = 1; num <= seatsPerRow && created < capacity; num++) {
                seats.add(Seat.builder()
                        .hall(hall)
                        .rowLabel(rowLabel)
                        .seatNumber(num)
                        .seatType(type)
                        .build());
                created++;
            }
        }
        seatRepository.saveAll(seats);
    }

    @Transactional
    public CinemaDto updateCinema(Long id, CinemaRequest request) {
        Cinema cinema = cinemaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id: " + id));

        cinema.setName(request.getName());
        cinema.setAddress(request.getAddress());
        cinema.setCity(request.getCity());
        cinema.setPhone(request.getPhone());
        cinema.setEmail(request.getEmail());
        cinema.setImageUrl(request.getImageUrl());

        return CinemaDto.from(cinemaRepository.save(cinema));
    }

    @Transactional
    public void deleteCinema(Long id) {
        if (!cinemaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cinema not found with id: " + id);
        }
        cinemaRepository.deleteById(id);
    }
}
