package com.rentvideo.service;

import com.rentvideo.dto.RentalResponse;
import com.rentvideo.entity.Rental;
import com.rentvideo.entity.User;
import com.rentvideo.entity.Video;
import com.rentvideo.exception.BusinessRuleException;
import com.rentvideo.exception.ResourceNotFoundException;
import com.rentvideo.repository.RentalRepository;
import com.rentvideo.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RentalService {

    private final RentalRepository rentalRepository;
    private final VideoRepository videoRepository;

    @Transactional
    public RentalResponse rent(Long videoId, User user) {
        if (rentalRepository.countByUserAndActiveTrue(user) >= 2) {
            throw new BusinessRuleException("Maximum of 2 active rentals allowed");
        }
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("Video not found: " + videoId));
        if (!video.getAvailable()) {
            throw new BusinessRuleException("Video is not available for rent");
        }
        video.setAvailable(false);
        videoRepository.save(video);

        Rental rental = Rental.builder()
                .user(user)
                .video(video)
                .rentedAt(LocalDateTime.now())
                .build();
        return toResponse(rentalRepository.save(rental));
    }

    @Transactional
    public RentalResponse returnVideo(Long videoId, User user) {
        Rental rental = rentalRepository.findByUserAndVideoIdAndActiveTrue(user, videoId)
                .orElseThrow(() -> new ResourceNotFoundException("Active rental not found for this video"));

        rental.setReturnedAt(LocalDateTime.now());
        rental.setActive(false);

        Video video = rental.getVideo();
        video.setAvailable(true);
        videoRepository.save(video);

        return toResponse(rentalRepository.save(rental));
    }

    public List<RentalResponse> getMyRentals(User user) {
        return rentalRepository.findByUser(user).stream()
                .map(this::toResponse)
                .toList();
    }

    private RentalResponse toResponse(Rental rental) {
        RentalResponse res = new RentalResponse();
        res.setId(rental.getId());
        res.setVideoId(rental.getVideo().getId());
        res.setVideoTitle(rental.getVideo().getTitle());
        res.setRentedAt(rental.getRentedAt());
        res.setReturnedAt(rental.getReturnedAt());
        res.setActive(rental.getActive());
        return res;
    }
}
