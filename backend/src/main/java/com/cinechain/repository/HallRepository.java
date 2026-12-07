package com.cinechain.repository;

import com.cinechain.entity.Hall;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HallRepository extends JpaRepository<Hall, Long> {
    @Override
    @EntityGraph(attributePaths = {"cinema"})
    List<Hall> findAll();

    @Override
    @EntityGraph(attributePaths = {"cinema"})
    Optional<Hall> findById(Long id);

    @EntityGraph(attributePaths = {"cinema"})
    List<Hall> findByCinemaId(Long cinemaId);
}
