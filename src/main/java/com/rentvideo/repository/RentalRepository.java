package com.rentvideo.repository;

import com.rentvideo.entity.Rental;
import com.rentvideo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    List<Rental> findByUser(User user);
    long countByUserAndActiveTrue(User user);
    java.util.Optional<Rental> findByUserAndVideoIdAndActiveTrue(User user, Long videoId);
}
