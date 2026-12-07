package com.cinechain.service;

import com.cinechain.dto.hall.HallDto;
import com.cinechain.dto.hall.HallRequest;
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
public class HallService {

    private final HallRepository hallRepository;
    private final CinemaRepository cinemaRepository;
    private final SeatRepository seatRepository;

    public List<HallDto> getAllHalls() {
        return hallRepository.findAll().stream().map(HallDto::from).toList();
    }

    public List<HallDto> getByCinemaId(Long cinemaId) {
        return hallRepository.findByCinemaId(cinemaId).stream().map(HallDto::from).toList();
    }

    public HallDto getHallById(Long id) {
        Hall hall = hallRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hall not found with id: " + id));
        return HallDto.from(hall);
    }

    @Transactional
    public HallDto createHall(HallRequest request) {
        Cinema cinema = cinemaRepository.findById(request.getCinemaId())
                .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id: " + request.getCinemaId()));

        Hall hall = Hall.builder()
                .name(request.getName())
                .totalCapacity(request.getTotalCapacity())
                .cinema(cinema)
                .build();

        Hall savedHall = hallRepository.save(hall);
        generateSeatsForHall(savedHall);
        return HallDto.from(savedHall);
    }

    private void generateSeatsForHall(Hall hall) {
        int capacity = (hall.getTotalCapacity() != null && hall.getTotalCapacity() > 0) ? hall.getTotalCapacity() : 80;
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
    public HallDto updateHall(Long id, HallRequest request) {
        Hall hall = hallRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hall not found with id: " + id));

        if (!hall.getCinema().getId().equals(request.getCinemaId())) {
            Cinema cinema = cinemaRepository.findById(request.getCinemaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id: " + request.getCinemaId()));
            hall.setCinema(cinema);
        }

        hall.setName(request.getName());
        hall.setTotalCapacity(request.getTotalCapacity());

        return HallDto.from(hallRepository.save(hall));
    }

    @Transactional
    public void deleteHall(Long id) {
        if (!hallRepository.existsById(id)) {
            throw new ResourceNotFoundException("Hall not found with id: " + id);
        }
        hallRepository.deleteById(id);
    }
}
