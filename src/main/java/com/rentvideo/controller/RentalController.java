package com.rentvideo.controller;

import com.rentvideo.dto.RentalResponse;
import com.rentvideo.entity.User;
import com.rentvideo.service.RentalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RentalController {

    private final RentalService rentalService;

    @PostMapping("/videos/{videoId}/rent")
    public ResponseEntity<RentalResponse> rent(@PathVariable Long videoId,
                                               @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(rentalService.rent(videoId, user));
    }

    @PostMapping("/videos/{videoId}/return")
    public ResponseEntity<RentalResponse> returnVideo(@PathVariable Long videoId,
                                                      @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(rentalService.returnVideo(videoId, user));
    }

    @GetMapping("/rentals/my")
    public ResponseEntity<List<RentalResponse>> myRentals(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(rentalService.getMyRentals(user));
    }
}
