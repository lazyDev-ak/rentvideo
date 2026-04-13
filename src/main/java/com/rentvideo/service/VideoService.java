package com.rentvideo.service;

import com.rentvideo.dto.VideoRequest;
import com.rentvideo.dto.VideoResponse;
import com.rentvideo.entity.Video;
import com.rentvideo.exception.ResourceNotFoundException;
import com.rentvideo.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;
    private final ModelMapper modelMapper;

    public List<VideoResponse> getAll() {
        return videoRepository.findAll().stream()
                .map(v -> modelMapper.map(v, VideoResponse.class))
                .toList();
    }

    public VideoResponse getById(Long id) {
        Video video = findOrThrow(id);
        return modelMapper.map(video, VideoResponse.class);
    }

    public VideoResponse create(VideoRequest request) {
        Video video = modelMapper.map(request, Video.class);
        video.setAvailable(true);
        return modelMapper.map(videoRepository.save(video), VideoResponse.class);
    }

    public VideoResponse update(Long id, VideoRequest request) {
        Video video = findOrThrow(id);
        video.setTitle(request.getTitle());
        video.setDirector(request.getDirector());
        video.setGenre(request.getGenre());
        return modelMapper.map(videoRepository.save(video), VideoResponse.class);
    }

    public void delete(Long id) {
        findOrThrow(id);
        videoRepository.deleteById(id);
    }

    private Video findOrThrow(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Video not found: " + id));
    }
}
