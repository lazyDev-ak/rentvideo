package com.rentvideo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VideoRequest {
    @NotBlank
    private String title;
    private String director;
    private String genre;
}
